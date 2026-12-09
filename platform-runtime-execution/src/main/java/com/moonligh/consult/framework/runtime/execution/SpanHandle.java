package com.moonligh.consult.framework.runtime.execution;

import com.moonligh.consult.framework.runtime.contract.ExecutionContext;
import com.moonligh.consult.framework.runtime.contract.SpanStatus;

public record SpanHandle(
        String spanId,
        String runId,
        String parentSpanId,
        int sequence,
        String stageCode,
        SpanStatus status,
        ExecutionContext context) {}
