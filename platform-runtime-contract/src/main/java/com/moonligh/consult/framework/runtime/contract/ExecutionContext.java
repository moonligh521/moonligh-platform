package com.moonligh.consult.framework.runtime.contract;

import java.time.Instant;

public record ExecutionContext(
        AggregateRef aggregate,
        String runId,
        String traceId,
        String parentRunId,
        String stageCode,
        String releaseBundleId,
        Instant deadlineAt,
        String idempotencyKey) {

    public ExecutionContext {
        if (aggregate == null) {
            throw new IllegalArgumentException("aggregate is required");
        }
        if (runId == null || runId.isBlank()) {
            throw new IllegalArgumentException("runId is required");
        }
        if (traceId == null || traceId.isBlank()) {
            throw new IllegalArgumentException("traceId is required");
        }
        if (stageCode != null && !stageCode.isBlank()) {
            StageCodeRegistry.requireKnown(stageCode);
        }
    }

    public ExecutionContext withStage(String nextStageCode) {
        return new ExecutionContext(
                aggregate,
                runId,
                traceId,
                parentRunId,
                nextStageCode,
                releaseBundleId,
                deadlineAt,
                idempotencyKey);
    }
}
