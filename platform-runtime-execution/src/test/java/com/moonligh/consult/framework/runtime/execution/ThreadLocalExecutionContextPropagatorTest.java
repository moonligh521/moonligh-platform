package com.moonligh.consult.framework.runtime.execution;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.moonligh.consult.framework.runtime.contract.AggregateRef;
import com.moonligh.consult.framework.runtime.contract.AggregateTypes;
import com.moonligh.consult.framework.runtime.contract.ExecutionContext;
import com.moonligh.consult.framework.runtime.contract.StageCodeRegistry;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ThreadLocalExecutionContextPropagatorTest {

    @BeforeEach
    void registerStage() {
        StageCodeRegistry.clearForTest();
        StageCodeRegistry.register("DRAFT_S1");
    }

    @AfterEach
    void clear() {
        StageCodeRegistry.clearForTest();
        new ThreadLocalExecutionContextPropagator().bind(null);
    }

    @Test
    void wrapRestoresPreviousContextAfterThreadReuse() throws Exception {
        ThreadLocalExecutionContextPropagator propagator = new ThreadLocalExecutionContextPropagator();
        ExecutionContext outer = context("run-outer");
        ExecutionContext inner = context("run-inner");
        propagator.bind(outer);
        AtomicReference<String> seenInner = new AtomicReference<>();
        propagator.wrap(inner, () -> seenInner.set(propagator.current().orElseThrow().runId())).run();
        assertEquals("run-inner", seenInner.get());
        assertEquals("run-outer", propagator.current().orElseThrow().runId());
        assertTrue(propagator.wrap(inner, () -> "ok").call().equals("ok"));
        assertEquals("run-outer", propagator.current().orElseThrow().runId());
    }

    private static ExecutionContext context(String runId) {
        return new ExecutionContext(
                new AggregateRef(AggregateTypes.DRAFT, "task-1", "tenant-a", "owner-1"),
                runId,
                "trace-" + runId,
                null,
                "DRAFT_S1",
                "bundle-1",
                null,
                null);
    }
}
