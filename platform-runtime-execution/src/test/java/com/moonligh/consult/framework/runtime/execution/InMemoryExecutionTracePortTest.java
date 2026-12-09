package com.moonligh.consult.framework.runtime.execution;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.moonligh.consult.framework.runtime.contract.AggregateRef;
import com.moonligh.consult.framework.runtime.contract.AggregateTypes;
import com.moonligh.consult.framework.runtime.contract.ExecutionContext;
import com.moonligh.consult.framework.runtime.contract.RunStatus;
import com.moonligh.consult.framework.runtime.contract.SpanStatus;
import com.moonligh.consult.framework.runtime.contract.StageCodeRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InMemoryExecutionTracePortTest {

    private static final String STAGE = "ANALYSIS_P05";

    private InMemoryExecutionTracePort port;

    @BeforeEach
    void registerStage() {
        StageCodeRegistry.clearForTest();
        StageCodeRegistry.register(STAGE);
        StageCodeRegistry.register("ANALYSIS_P06");
        port = new InMemoryExecutionTracePort();
    }

    @AfterEach
    void clearRegistry() {
        StageCodeRegistry.clearForTest();
    }

    @Test
    void sameTenantTypeAndIdempotencyKeyReuseOneRun() {
        StartRunCommand first = command("tenant-a", "key-1");
        ExecutionContext one = port.startRun(first);
        ExecutionContext two = port.startRun(command("tenant-a", "key-1"));
        assertEquals(one.runId(), two.runId());
        assertEquals(1, port.findByIdempotencyKey("tenant-a", AggregateTypes.CASE_ANALYSIS, "key-1").stream().count());
    }

    @Test
    void otherTenantMayReuseTheSameIdempotencyKey() {
        ExecutionContext one = port.startRun(command("tenant-a", "shared"));
        ExecutionContext two = port.startRun(command("tenant-b", "shared"));
        assertNotEquals(one.runId(), two.runId());
    }

    @Test
    void nestedSpansKeepParentAndSequence() {
        ExecutionContext ctx = port.startRun(command("tenant-a", "span-1"));
        SpanHandle parent = port.startSpan(ctx, new StartSpanCommand(STAGE, null));
        SpanHandle child = port.startSpan(ctx, new StartSpanCommand("ANALYSIS_P06", parent.spanId()));
        assertEquals(1, parent.sequence());
        assertEquals(2, child.sequence());
        assertEquals(parent.spanId(), child.parentSpanId());
        ExecutionRunView view = port.findByRunId(ctx.runId()).orElseThrow();
        assertEquals(2, view.spans().size());
    }

    @Test
    void failedSpanDoesNotReplaceSuccessfulRunOutcome() {
        ExecutionContext ctx = port.startRun(command("tenant-a", "outcome-1"));
        SpanHandle span = port.startSpan(ctx, new StartSpanCommand(STAGE, null));
        port.finishSpan(span, SpanOutcome.failed("SPAN_ERROR"));
        port.finishRun(ctx, RunOutcome.succeeded());
        ExecutionRunView view = port.findByRunId(ctx.runId()).orElseThrow();
        assertEquals(RunStatus.SUCCEEDED, view.status());
        assertEquals(SpanStatus.FAILED, view.spans().get(0).status());
    }

    @Test
    void spanObservationFailureDoesNotOverrideBusinessResult() {
        ExecutionContext ctx = port.startRun(command("tenant-a", "obs-1"));
        port.failNextSpanWrite();
        String result = port.inSpan(ctx, new StartSpanCommand(STAGE, null), () -> "business-result");
        assertEquals("business-result", result);
        port.finishRun(ctx, RunOutcome.succeeded());
        assertEquals(RunStatus.SUCCEEDED, port.findByRunId(ctx.runId()).orElseThrow().status());
    }

    @Test
    void unknownStageCodeIsRejected() {
        ExecutionContext ctx = port.startRun(command("tenant-a", "stage-1"));
        assertThrows(
                IllegalArgumentException.class,
                () -> port.startSpan(ctx, new StartSpanCommand("FRONTEND_INPUT", null)));
    }

    private static StartRunCommand command(String tenantId, String idempotencyKey) {
        return new StartRunCommand(
                new AggregateRef(AggregateTypes.CASE_ANALYSIS, "session-1", tenantId, "owner-1"),
                STAGE,
                "bundle-1",
                null,
                idempotencyKey,
                null,
                null,
                null);
    }
}
