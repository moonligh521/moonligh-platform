package com.moonligh.consult.framework.model;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;

/**
 * 一个供应商的熔断和舱壁。限流和顶满之后的超时不记入熔断。
 */
final class ProviderGuard {
    /** 最近多少次调用参与失败率。 */
    private static final int WINDOW_SIZE = 20;
    /** 少于此次数不计算失败率。 */
    private static final int MINIMUM_CALLS = 10;
    /** 失败率达到该百分比就打开熔断。 */
    private static final float FAILURE_RATE_PERCENT = 50;
    /** 熔断打开后保持的秒数。 */
    private static final int OPEN_SECONDS = 30;
    /** 半开时允许的探测次数。 */
    private static final int HALF_OPEN_CALLS = 1;
    /** 客户端参数错误。不记入熔断。 */
    static final int HTTP_BAD_REQUEST = 400;
    /** 客户端鉴权失败。不记入熔断。 */
    static final int HTTP_UNAUTHORIZED = 401;
    /** 限流记忆保持的毫秒数。 */
    private static final long RATE_LIMIT_MEMORY_MS = 60_000L;

    /** 该供应商的熔断。 */
    private final CircuitBreaker breaker;
    /** 该供应商的舱壁。 */
    private final Bulkhead bulkhead;
    /** 最近一次限流的失效时间。这段时间内的超时视为被堵住，不记熔断。 */
    private volatile long rateLimitedUntil;

    private ProviderGuard(CircuitBreaker breaker, Bulkhead bulkhead) {
        this.breaker = breaker;
        this.bulkhead = bulkhead;
    }

    /**
     * 按与手写熔断相同的窗口创建一个守卫。
     *
     * @param name 熔断和舱壁的名字，同一进程内不可重复
     * @param maxConcurrent 同时打该供应商的上限，至少为 1
     * @param acquireWaitMs 舱壁已满时最多再等的毫秒
     * @return 守卫
     */
    static ProviderGuard open(String name, int maxConcurrent, int acquireWaitMs) {
        return open(name, maxConcurrent, acquireWaitMs, OPEN_SECONDS);
    }

    /**
     * 按给定的打开秒数创建一个守卫。
     *
     * @param name 熔断和舱壁的名字
     * @param maxConcurrent 同时打该供应商的上限，至少为 1
     * @param acquireWaitMs 舱壁已满时最多再等的毫秒
     * @param openSeconds 打开后保持的秒数
     * @return 守卫
     */
    static ProviderGuard open(String name, int maxConcurrent, int acquireWaitMs, int openSeconds) {
        // 计数窗口与原来的手写熔断相同。
        CircuitBreakerConfig breakerConfig = CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(WINDOW_SIZE)
                .minimumNumberOfCalls(MINIMUM_CALLS)
                .failureRateThreshold(FAILURE_RATE_PERCENT)
                .waitDurationInOpenState(Duration.ofSeconds(openSeconds))
                .permittedNumberOfCallsInHalfOpenState(HALF_OPEN_CALLS)
                .build();
        // 舱壁至少 1 路，等待不超过调用方给出的毫秒。
        BulkheadConfig bulkheadConfig = BulkheadConfig.custom()
                .maxConcurrentCalls(Math.max(1, maxConcurrent))
                .maxWaitDuration(Duration.ofMillis(Math.max(0, acquireWaitMs)))
                .build();
        return new ProviderGuard(CircuitBreaker.of(name, breakerConfig), Bulkhead.of(name, bulkheadConfig));
    }

    /** 熔断是否处于打开。半开不算打开，下一次调用可以做探测。 */
    boolean isOpen() {
        return breaker.getState() == CircuitBreaker.State.OPEN;
    }

    /**
     * 占用一个舱壁许可。已满且等待超时返回 empty。
     *
     * @return 拿到的许可。没拿到时为空
     */
    Permit acquireBulkhead() {
        // 已满则这次没有许可，调用方不再发 HTTP。
        try {
            bulkhead.acquirePermission();
        } catch (BulkheadFullException full) {
            return null;
        }
        // 拿走后剩余为 0，随后的超时不记入熔断。
        boolean atCapacity = bulkhead.getMetrics().getAvailableConcurrentCalls() == 0;
        return new Permit(atCapacity);
    }

    /** 归还舱壁许可。 */
    void releaseBulkhead() {
        bulkhead.releasePermission();
    }

    /**
     * 向熔断申请一次调用。打开且未到半开时返回 false。
     *
     * @return 允许打出去时为 true
     */
    boolean acquireBreaker() {
        // 打开且未到半开时拒绝。等到时间后，这一次会进入半开。
        try {
            breaker.acquirePermission();
            return true;
        } catch (CallNotPermittedException denied) {
            return false;
        }
    }

    /** 记下刚发生过限流。随后一小段时间里的超时不记入熔断。 */
    void markRateLimited() {
        rateLimitedUntil = System.currentTimeMillis() + RATE_LIMIT_MEMORY_MS;
    }

    /** 近一分钟内是否限流过。 */
    boolean recentRateLimit() {
        return System.currentTimeMillis() < rateLimitedUntil;
    }

    /**
     * 结束这一次熔断记账。
     *
     * @param success 拿到了可用正文
     * @param countAsOutage 连接失败、普通 5xx，或未顶满且无限流记忆时的超时
     * @param startedNanos 调用开始时间
     */
    void finish(boolean success, boolean countAsOutage, long startedNanos) {
        long elapsed = Math.max(0, System.nanoTime() - startedNanos);
        // 成功降低失败率。半开时这一次会关上熔断。
        if (success) {
            breaker.onSuccess(elapsed, TimeUnit.NANOSECONDS);
            return;
        }
        // 宕机抬高失败率。半开时这一次会重新打开。
        if (countAsOutage) {
            breaker.onError(elapsed, TimeUnit.NANOSECONDS, new java.io.IOException("provider-down"));
            return;
        }
        // 限流、客户端错误和顶满后的超时不改变失败率。
        breaker.releasePermission();
    }

    /**
     * 这次失败要不要记入熔断。
     *
     * @param status 网关状态
     * @param httpStatus HTTP 状态。没有响应时为 0
     * @param rateLimited 429，或带 Retry-After 的 503
     * @param atCapacity 这次拿走许可后舱壁已无剩余
     * @param recentRateLimit 近一分钟内限流过
     * @return 要记入时为 true
     */
    static boolean countsAsOutage(ModelStatus status, int httpStatus, boolean rateLimited, boolean atCapacity,
                                  boolean recentRateLimit) {
        // 限流和客户端错误不记宕机。
        if (rateLimited || httpStatus == HTTP_BAD_REQUEST || httpStatus == HTTP_UNAUTHORIZED) {
            return false;
        }
        // 舱壁已满，或刚被限流过，这时的超时视为被堵住。
        if (status == ModelStatus.TIMEOUT && (atCapacity || recentRateLimit)) {
            return false;
        }
        // 忙和熔断打开本身不再记一次失败。
        return status != ModelStatus.SUCCESS && status != ModelStatus.BUSY && status != ModelStatus.BREAKER_OPEN;
    }

    /**
     * 一次舱壁占用。
     *
     * @param atCapacity 拿走后已经没有剩余许可
     */
    record Permit(boolean atCapacity) {
    }
}
