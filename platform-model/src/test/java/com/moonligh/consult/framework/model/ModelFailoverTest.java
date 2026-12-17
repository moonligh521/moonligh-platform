package com.moonligh.consult.framework.model;

import com.sun.net.httpserver.HttpServer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 主模型失败后再试一次，限流不打开熔断，舱壁满时不再打出去。 */
class ModelFailoverTest {
    private HttpServer primary;
    private HttpServer fallback;
    private final List<ExecutorService> pools = new ArrayList<>();
    private final AtomicInteger primaryHits = new AtomicInteger();
    private final AtomicInteger fallbackHits = new AtomicInteger();

    @AfterEach
    void stop() {
        if (primary != null) {
            primary.stop(0);
        }
        if (fallback != null) {
            fallback.stop(0);
        }
        for (ExecutorService pool : pools) {
            pool.shutdownNow();
        }
    }

    @Test
    void primaryFailureRetriesOnceThenUsesFallback() throws IOException {
        primary = server(primaryHits, 500, "x", 0);
        fallback = server(fallbackHits, 200, "{\"ok\":true}", 0);
        ModelReply reply = complete(8, 50);
        assertEquals(ModelStatus.SUCCESS, reply.status());
        assertEquals("{\"ok\":true}", reply.content());
        assertEquals(2, primaryHits.get());
        assertEquals(1, fallbackHits.get());
    }

    @Test
    void bothProvidersFailWithoutThrowing() throws IOException {
        primary = server(primaryHits, 500, "x", 0);
        fallback = server(fallbackHits, 500, "x", 0);
        ModelReply reply = complete(8, 50);
        assertEquals(ModelStatus.UNAVAILABLE, reply.status());
        assertEquals(2, primaryHits.get());
        assertEquals(1, fallbackHits.get());
    }

    @Test
    void rateLimitDoesNotOpenBreaker() throws IOException {
        primary = server(primaryHits, 429, "x", 0);
        fallback = server(fallbackHits, 200, "ok", 0);
        ModelGateway gateway = gateway();
        assertEquals(ModelStatus.SUCCESS, complete(gateway, 8, 50).status());
        int afterFirst = primaryHits.get();
        assertEquals(2, afterFirst);
        assertFalse(gateway.providerOpen(new ModelEndpoint("primary", url(primary), "k")));
        assertEquals(ModelStatus.SUCCESS, complete(gateway, 8, 50).status());
        assertTrue(primaryHits.get() > afterFirst);
    }

    @Test
    void timeoutAtCapacityDoesNotOpenBreaker() throws IOException {
        primary = server(primaryHits, 200, "slow", 400);
        fallback = server(fallbackHits, 200, "ok", 0);
        ModelGateway gateway = gateway();
        complete(gateway, 1, 50, 80);
        assertFalse(gateway.providerOpen(new ModelEndpoint("primary", url(primary), "k")));
        int hits = primaryHits.get();
        complete(gateway, 1, 50, 80);
        assertTrue(primaryHits.get() > hits);
    }

    @Test
    void repeatedTimeoutsOpenBreaker() throws IOException {
        primary = server(primaryHits, 200, "slow", 400);
        fallback = server(fallbackHits, 200, "ok", 0);
        ModelGateway gateway = gateway();
        for (int i = 0; i < 5; i++) {
            complete(gateway, 8, 50, 80);
        }
        int sent = primaryHits.get();
        assertTrue(sent >= 10);
        complete(gateway, 8, 50, 80);
        assertEquals(sent, primaryHits.get());
        assertEquals(6, fallbackHits.get());
    }

    @Test
    void clientErrorDoesNotOpenBreaker() throws IOException {
        primary = server(primaryHits, 400, "x", 0);
        fallback = server(fallbackHits, 200, "ok", 0);
        ModelGateway gateway = gateway();
        assertEquals(ModelStatus.SUCCESS, complete(gateway, 8, 50).status());
        assertEquals(1, primaryHits.get());
        assertFalse(gateway.providerOpen(new ModelEndpoint("primary", url(primary), "k")));
        complete(gateway, 8, 50);
        assertEquals(2, primaryHits.get());
    }

    @Test
    void fullBulkheadReturnsBusyWithoutAnotherRequest() throws Exception {
        primary = server(primaryHits, 200, "hold", 800);
        fallback = server(fallbackHits, 200, "ok", 0);
        ModelGateway gateway = gateway();
        Thread holder = new Thread(() -> complete(gateway, 1, 30, 2000), "model-failover-holder");
        holder.start();
        Thread.sleep(80);
        ModelReply busy = complete(gateway, 1, 30, 2000);
        assertEquals(ModelStatus.BUSY, busy.status());
        assertEquals(1, primaryHits.get());
        assertEquals(0, fallbackHits.get());
        holder.join();
    }

    @Test
    void halfOpenProbeClosesAfterSuccess() throws InterruptedException {
        ProviderGuard guard = ProviderGuard.open("half-open-ok", 4, 10, 1);
        for (int i = 0; i < 10; i++) {
            assertTrue(guard.acquireBreaker());
            guard.finish(false, true, System.nanoTime());
        }
        assertTrue(guard.isOpen());
        Thread.sleep(1100);
        assertTrue(guard.acquireBreaker());
        guard.finish(true, false, System.nanoTime());
        assertFalse(guard.isOpen());
    }

    @Test
    void failedHalfOpenProbeReopens() throws InterruptedException {
        ProviderGuard guard = ProviderGuard.open("half-open-fail", 4, 10, 1);
        for (int i = 0; i < 10; i++) {
            assertTrue(guard.acquireBreaker());
            guard.finish(false, true, System.nanoTime());
        }
        Thread.sleep(1100);
        assertTrue(guard.acquireBreaker());
        guard.finish(false, true, System.nanoTime());
        assertTrue(guard.isOpen());
        assertFalse(guard.acquireBreaker());
    }

    private ModelReply complete(int maxConcurrency, int acquireWaitMs) throws IOException {
        return complete(gateway(), maxConcurrency, acquireWaitMs, 2000);
    }

    private ModelReply complete(ModelGateway gateway, int maxConcurrency, int acquireWaitMs) {
        return complete(gateway, maxConcurrency, acquireWaitMs, 2000);
    }

    private ModelReply complete(ModelGateway gateway, int maxConcurrency, int acquireWaitMs, int timeoutMs) {
        ModelEndpoint primaryEndpoint = new ModelEndpoint("primary", url(primary), "k");
        ModelEndpoint fallbackEndpoint = new ModelEndpoint("fallback", url(fallback), "k");
        return gateway.complete(primaryEndpoint, fallbackEndpoint, "s", "u", timeoutMs, maxConcurrency, acquireWaitMs);
    }

    private static ModelGateway gateway() {
        ModelProperties props = new ModelProperties();
        props.setApiKey("test-key");
        props.setBaseUrl("http://127.0.0.1");
        return new ModelGateway(props, null, new SimpleMeterRegistry());
    }

    private static String url(HttpServer server) {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private ExecutorService serverPool() {
        ThreadPoolExecutor pool = new ThreadPoolExecutor(4, 8, 1, TimeUnit.SECONDS,
                new SynchronousQueue<>(),
                runnable -> {
                    Thread thread = new Thread(runnable, "model-failover-http");
                    thread.setDaemon(true);
                    return thread;
                },
                new ThreadPoolExecutor.AbortPolicy());
        pools.add(pool);
        return pool;
    }

    private HttpServer server(AtomicInteger hits, int status, String content, int delayMs) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        ExecutorService pool = serverPool();
        server.setExecutor(pool);
        server.createContext("/chat/completions", exchange -> {
            hits.incrementAndGet();
            if (delayMs > 0) {
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                }
            }
            byte[] bytes = ("{\"choices\":[{\"message\":{\"content\":" + quote(content) + "}}]}").getBytes(StandardCharsets.UTF_8);
            if (status == 429) {
                exchange.getResponseHeaders().add("Retry-After", "0");
            }
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
        return server;
    }

    private static String quote(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
