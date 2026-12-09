package com.moonligh.consult.framework.runtime.execution;

import com.moonligh.consult.framework.runtime.contract.SpanStatus;

public record SpanOutcome(SpanStatus status, String errorCode) {

    public static SpanOutcome succeeded() {
        return new SpanOutcome(SpanStatus.SUCCEEDED, null);
    }

    public static SpanOutcome failed(String errorCode) {
        return new SpanOutcome(SpanStatus.FAILED, errorCode);
    }
}
