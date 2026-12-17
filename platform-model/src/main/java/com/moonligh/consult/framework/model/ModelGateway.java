package com.moonligh.consult.framework.model;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.moonligh.consult.framework.observability.AgentGeneration;
import com.moonligh.consult.framework.observability.AgentTrace;
import com.moonligh.consult.framework.observability.AgentTraceNames;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

/**
 * 所有大模型调用的唯一出口：按供应商限流和熔断、超时、可选的第二家兜底，可选 Redis 缓存。不打印原话和密钥。
 * 缓存只存调用方校验过的回复，由调用方 {@link #remember} 写入。
 */
public class ModelGateway {

    private static final Logger log = LoggerFactory.getLogger(ModelGateway.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    /** Retry-After 最多再等的毫秒数。 */
    private static final long MAX_RETRY_AFTER_MS = 2_000L;

    private final ModelProperties props;
    private final StringRedisTemplate redis;
    private final MeterRegistry meters;
    private final HttpClient http;
    private final Map<ModelPurpose, ProviderGuard> guards = new EnumMap<>(ModelPurpose.class);
    private final Map<String, ProviderGuard> endpointGuards = new ConcurrentHashMap<>();
    private final ModelQuota quota;
    private final AgentTrace trace;

    public ModelGateway(ModelProperties props, StringRedisTemplate redis, MeterRegistry meters) {
        this(props, redis, meters, ModelQuota.NONE, AgentTrace.NOOP);
    }

    public ModelGateway(ModelProperties props, StringRedisTemplate redis, MeterRegistry meters, ModelQuota quota) {
        this(props, redis, meters, quota, AgentTrace.NOOP);
    }

    public ModelGateway(
            ModelProperties props,
            StringRedisTemplate redis,
            MeterRegistry meters,
            ModelQuota quota,
            AgentTrace trace) {
        this.props = props;
        this.redis = redis;
        this.meters = meters;
        this.quota = quota == null ? ModelQuota.NONE : quota;
        this.trace = trace == null ? AgentTrace.NOOP : trace;
        int connect = Math.max(props.getSafety().getTimeoutMs(), props.getComplaint().getTimeoutMs());
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(connect)).build();
        for (ModelPurpose purpose : ModelPurpose.values()) {
            ModelProperties.Lane lane = props.lane(purpose);
            guards.put(purpose, ProviderGuard.open(purpose.name(), lane.getMaxConcurrency(), lane.getAcquireWaitMs()));
        }
        if (!hasKey()) {
            log.warn("model api-key 为空：安全模型与主诉模型都会回报不可用，按各节点兜底走");
        }
    }

    public boolean hasKey() {
        return props.getApiKey() != null && !props.getApiKey().isBlank();
    }

    public String modelName() {
        return props.getModelName();
    }

    public ModelProperties.Lane lane(ModelPurpose purpose) {
        return props.lane(purpose);
    }

    /** 调一次。cacheKey 非空时先查缓存。 */
    public ModelReply chat(ModelPurpose purpose, String system, String user, String cacheKey, int maxTokens) {
        long started = System.nanoTime();
        if (cacheKey != null) {
            String cached = readCache(cacheKey);
            if (cached != null) {
                count(purpose, ModelStatus.SUCCESS, true);
                ModelReply reply = new ModelReply(ModelStatus.SUCCESS, cached, 0, props.getModelName(), true, 0, 0);
                recordGeneration(purpose, system, user, reply, 0);
                return reply;
            }
        }
        ProviderGuard guard = guards.get(purpose);
        ModelProperties.Lane lane = props.lane(purpose);
        ProviderGuard.Permit slot = guard.acquireBulkhead();
        if (slot == null) {
            count(purpose, ModelStatus.BUSY, false);
            ModelReply reply = ModelReply.failed(ModelStatus.BUSY, elapsed(started), props.getModelName());
            recordGeneration(purpose, system, user, reply, 0);
            return reply;
        }
        // 本实例和全局共用一个等待预算，总等待不超过 acquireWaitMs
        ModelQuota.Permit permit = quota.acquire(purpose, lane.getAcquireWaitMs() - elapsed(started));
        if (permit == null) {
            guard.releaseBulkhead();
            count(purpose, ModelStatus.BUSY, false);
            ModelReply reply = ModelReply.failed(ModelStatus.BUSY, elapsed(started), props.getModelName());
            recordGeneration(purpose, system, user, reply, 0);
            return reply;
        }
        if (!guard.acquireBreaker()) {
            quota.release(permit);
            guard.releaseBulkhead();
            count(purpose, ModelStatus.BREAKER_OPEN, false);
            ModelReply reply = ModelReply.failed(ModelStatus.BREAKER_OPEN, 0, props.getModelName());
            recordGeneration(purpose, system, user, reply, 0);
            return reply;
        }
        try {
            Exchange exchange = exchange(new ModelEndpoint(props.getModelName(), props.getBaseUrl(), props.getApiKey()),
                    system, user, lane.getTimeoutMs(), maxTokens, purpose == ModelPurpose.COMPLAINT, false, started);
            settle(guard, exchange, slot.atCapacity(), started);
            count(purpose, exchange.reply().status(), false);
            Timer.builder("triage_model_latency")
                    .tag("purpose", purpose.name())
                    .publishPercentiles(0.5, 0.95, 0.99)
                    .register(meters)
                    .record(Duration.ofMillis(exchange.reply().latencyMs()));
            recordGeneration(purpose, system, user, exchange.reply(), 0);
            return exchange.reply();
        } finally {
            quota.release(permit);
            guard.releaseBulkhead();
        }
    }

    /**
     * 主模型失败后再试一次，仍失败就打兜底。限流不打开熔断。两家都失败时返回失败状态，不抛异常。
     *
     * @param primary 主模型
     * @param fallback 兜底模型。地址或模型名为空时不再打第二家
     * @param system 系统提示
     * @param user 用户内容
     * @param timeoutMs 单次 HTTP 超时
     * @param maxConcurrency 每一家的舱壁上限
     * @param acquireWaitMs 舱壁已满时最多再等的毫秒
     * @return 成功正文或失败状态
     */
    public ModelReply complete(ModelEndpoint primary, ModelEndpoint fallback, String system, String user,
                               int timeoutMs, int maxConcurrency, int acquireWaitMs) {
        // 主模型先打一次。成功就不再打第二家。
        Exchange first = callOne(primary, system, user, timeoutMs, 0, true, maxConcurrency, acquireWaitMs);
        if (first.reply().status() == ModelStatus.SUCCESS) {
            return first.reply();
        }
        // 舱壁已满时不再改打兜底，避免把压力转到另一家。
        if (first.reply().status() == ModelStatus.BUSY) {
            return first.reply();
        }
        // 限流、超时、5xx 和空正文再打一次主模型。
        boolean retrySame = first.rateLimited()
                || first.reply().status() == ModelStatus.TIMEOUT
                || first.reply().status() == ModelStatus.UNAVAILABLE
                || first.reply().status() == ModelStatus.INVALID_OUTPUT;
        // 参数错误和鉴权失败不重试主模型，这次直接改打兜底。
        if (first.httpStatus() == ProviderGuard.HTTP_BAD_REQUEST
                || first.httpStatus() == ProviderGuard.HTTP_UNAUTHORIZED) {
            retrySame = false;
        }
        // 熔断已经打开就跳过这次重试。
        if (retrySame && !guardFor(primary, maxConcurrency, acquireWaitMs).isOpen()) {
            // 限流按 Retry-After 短等。被中断则不再打。
            if (first.rateLimited() && !pause(first.retryAfterMs())) {
                return first.reply();
            }
            Exchange second = callOne(primary, system, user, timeoutMs, 0, true, maxConcurrency, acquireWaitMs);
            if (second.reply().status() == ModelStatus.SUCCESS) {
                return second.reply();
            }
            if (second.reply().status() == ModelStatus.BUSY) {
                return second.reply();
            }
        }
        // 没有兜底地址时，把第一次的失败交回去。
        if (fallback == null || fallback.model() == null || fallback.model().isBlank()
                || fallback.baseUrl() == null || fallback.baseUrl().isBlank()) {
            return first.reply();
        }
        // 兜底只打一次。
        return callOne(fallback, system, user, timeoutMs, 0, true, maxConcurrency, acquireWaitMs).reply();
    }

    /** 调用方校验通过后再写缓存，避免缓存不合格输出。 */
    public void remember(String cacheKey, String content) {
        if (cacheKey == null || content == null || redis == null) {
            return;
        }
        try {
            redis.opsForValue().set(cacheKey, content, Duration.ofHours(props.getCacheTtlHours()));
        } catch (RuntimeException error) {
            log.warn("写模型缓存失败 type={}", error.getClass().getSimpleName());
        }
    }

    public boolean breakerOpen(ModelPurpose purpose) {
        return guards.get(purpose).isOpen();
    }

    /** 该供应商的熔断是否打开。同一模型名和地址共用一个熔断。 */
    boolean providerOpen(ModelEndpoint endpoint) {
        ProviderGuard guard = endpointGuards.get(endpoint.model() + "@" + endpoint.baseUrl());
        return guard != null && guard.isOpen();
    }

    /** 打一家。舱壁已满或熔断打开时不发出 HTTP。 */
    private Exchange callOne(ModelEndpoint endpoint, String system, String user, int timeoutMs, int maxTokens,
                             boolean jsonObject, int maxConcurrency, int acquireWaitMs) {
        long started = System.nanoTime();
        ProviderGuard guard = guardFor(endpoint, maxConcurrency, acquireWaitMs);
        // 舱壁没占到就不发 HTTP。
        ProviderGuard.Permit slot = guard.acquireBulkhead();
        if (slot == null) {
            return Exchange.done(ModelReply.failed(ModelStatus.BUSY, elapsed(started), endpoint.model()), 0, false, 0);
        }
        try {
            // 熔断打开时不发 HTTP。半开会在这里放行一次探测。
            if (!guard.acquireBreaker()) {
                return Exchange.done(ModelReply.failed(ModelStatus.BREAKER_OPEN, elapsed(started), endpoint.model()),
                        0, false, 0);
            }
            // DeepSeek 默认会思考，关掉后 JSON 才落在 content 里。
            boolean thinkingOff = endpoint.baseUrl() != null && endpoint.baseUrl().contains("deepseek.com");
            Exchange exchange = exchange(endpoint, system, user, timeoutMs, maxTokens, jsonObject, thinkingOff, started);
            settle(guard, exchange, slot.atCapacity(), started);
            return exchange;
        } finally {
            guard.releaseBulkhead();
        }
    }

    /** 按结果记账。限流只留下记忆，不打开熔断。 */
    private static void settle(ProviderGuard guard, Exchange exchange, boolean atCapacity, long startedNanos) {
        // 限流只留下一分钟记忆，不记成宕机。
        if (exchange.rateLimited()) {
            guard.markRateLimited();
        }
        boolean success = exchange.reply().status() == ModelStatus.SUCCESS;
        boolean count = ProviderGuard.countsAsOutage(exchange.reply().status(), exchange.httpStatus(),
                exchange.rateLimited(), atCapacity, guard.recentRateLimit());
        guard.finish(success, count, startedNanos);
    }

    private ProviderGuard guardFor(ModelEndpoint endpoint, int maxConcurrency, int acquireWaitMs) {
        String name = endpoint.model() + "@" + endpoint.baseUrl();
        return endpointGuards.computeIfAbsent(name, key -> ProviderGuard.open(key, maxConcurrency, acquireWaitMs));
    }

    /** 短等 Retry-After。被中断时不再继续重试。 */
    private static boolean pause(long retryAfterMs) {
        long wait = Math.min(Math.max(retryAfterMs, 0), MAX_RETRY_AFTER_MS);
        if (wait == 0) {
            return true;
        }
        try {
            Thread.sleep(wait);
            return true;
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /** 发一次对话。状态码和 Retry-After 留给熔断记账。 */
    private Exchange exchange(ModelEndpoint endpoint, String system, String user, int timeoutMs, int maxTokens,
                              boolean jsonObject, boolean disableThinking, long started) {
        if (endpoint.apiKey() == null || endpoint.apiKey().isBlank() || endpoint.model() == null || endpoint.model().isBlank()) {
            return Exchange.done(ModelReply.failed(ModelStatus.UNAVAILABLE, 0, endpoint.model()), 0, false, 0);
        }
        try {
            var root = MAPPER.createObjectNode();
            root.put("model", endpoint.model());
            root.put("temperature", 0);
            if (maxTokens > 0) {
                root.put("max_tokens", maxTokens);
            }
            if (jsonObject) {
                root.set("response_format", MAPPER.createObjectNode().put("type", "json_object"));
            }
            if (disableThinking) {
                root.set("thinking", MAPPER.createObjectNode().put("type", "disabled"));
            }
            var messages = MAPPER.createArrayNode();
            messages.add(MAPPER.createObjectNode().put("role", "system").put("content", system));
            messages.add(MAPPER.createObjectNode().put("role", "user").put("content", user));
            root.set("messages", messages);
            // 只带供应商要求的头，不要把 traceparent / X-Trace-Id 传给供应商。
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(trimSlash(endpoint.baseUrl()) + "/chat/completions"))
                    .timeout(Duration.ofMillis(Math.max(timeoutMs, 1)))
                    .header("Authorization", "Bearer " + endpoint.apiKey())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(MAPPER.writeValueAsString(root)))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String retryHeader = response.headers().firstValue("Retry-After").orElse("");
            boolean rateLimited = response.statusCode() == 429
                    || (response.statusCode() == 503 && !retryHeader.isBlank());
            if (response.statusCode() >= 400) {
                log.error("model unavailable status={}", response.statusCode());
                return Exchange.done(ModelReply.failed(ModelStatus.UNAVAILABLE, elapsed(started), endpoint.model()),
                        response.statusCode(), rateLimited, retryMillis(retryHeader));
            }
            JsonNode body = MAPPER.readTree(response.body());
            String content = body.path("choices").path(0).path("message").path("content").asText("");
            int promptTokens = body.path("usage").path("prompt_tokens").asInt(0);
            int completionTokens = body.path("usage").path("completion_tokens").asInt(0);
            if (content.isBlank()) {
                return Exchange.done(new ModelReply(ModelStatus.INVALID_OUTPUT, null, elapsed(started), endpoint.model(),
                        false, promptTokens, completionTokens), response.statusCode(), false, 0);
            }
            return Exchange.done(new ModelReply(ModelStatus.SUCCESS, content, elapsed(started), endpoint.model(), false,
                    promptTokens, completionTokens), response.statusCode(), false, 0);
        } catch (HttpTimeoutException error) {
            log.error("model timeout");
            return Exchange.done(ModelReply.failed(ModelStatus.TIMEOUT, elapsed(started), endpoint.model()), 0, false, 0);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            return Exchange.done(ModelReply.failed(ModelStatus.UNAVAILABLE, elapsed(started), endpoint.model()), 0, false, 0);
        } catch (Exception error) {
            log.error("model unavailable type={}", error.getClass().getSimpleName(), error);
            return Exchange.done(ModelReply.failed(ModelStatus.UNAVAILABLE, elapsed(started), endpoint.model()), 0, false, 0);
        }
    }

    private static long retryMillis(String header) {
        if (header == null || header.isBlank()) {
            return 0;
        }
        try {
            return Long.parseLong(header.trim()) * 1000L;
        } catch (NumberFormatException error) {
            return 0;
        }
    }

    /** 一次 HTTP 的结果，供熔断决定记不记账。 */
    private record Exchange(ModelReply reply, int httpStatus, boolean rateLimited, long retryAfterMs) {
        private static Exchange done(ModelReply reply, int httpStatus, boolean rateLimited, long retryAfterMs) {
            return new Exchange(reply, httpStatus, rateLimited, retryAfterMs);
        }
    }

    private String readCache(String cacheKey) {
        if (redis == null) {
            return null;
        }
        try {
            return redis.opsForValue().get(cacheKey);
        } catch (RuntimeException error) {
            log.warn("读模型缓存失败 type={}", error.getClass().getSimpleName());
            return null;
        }
    }

    private void recordGeneration(
            ModelPurpose purpose, String system, String user, ModelReply reply, int retries) {
        try (AgentGeneration generation = trace.generation(AgentTraceNames.MODEL)) {
            generation.model(reply.modelName())
                    .attr("purpose", purpose.name())
                    .attr("status", reply.status().name())
                    .attr("cached", reply.cached())
                    .attr("latency_ms", reply.latencyMs())
                    .attr("retries", retries)
                    .usage(reply.promptTokens(), reply.completionTokens())
                    .input(system + "\n\n" + user)
                    .output(reply.content());
            if (reply.status() != ModelStatus.SUCCESS) {
                generation.fail(reply.status().name());
            }
        } catch (RuntimeException error) {
            log.warn("record model generation failed type={}", error.getClass().getSimpleName());
        }
    }

    private void count(ModelPurpose purpose, ModelStatus status, boolean cached) {
        meters.counter("triage_model_calls_total",
                "purpose", purpose.name(), "status", status.name(), "cached", String.valueOf(cached)).increment();
    }

    private static long elapsed(long started) {
        return (System.nanoTime() - started) / 1_000_000;
    }

    private static String trimSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
