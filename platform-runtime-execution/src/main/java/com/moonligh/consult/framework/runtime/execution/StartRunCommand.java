package com.moonligh.consult.framework.runtime.execution;

import com.moonligh.consult.framework.runtime.contract.AggregateRef;
import java.time.Instant;

public record StartRunCommand(
        AggregateRef aggregate,
        String stageCode,
        String releaseBundleId,
        Instant deadlineAt,
        String idempotencyKey,
        String parentRunId,
        String traceId,
        String runId) {}
