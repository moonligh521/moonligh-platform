package com.moonligh.consult.framework.runtime.execution;

import com.moonligh.consult.framework.runtime.contract.RunStatus;

public record RunOutcome(RunStatus status, String errorCode, String errorMessage) {

    public static RunOutcome succeeded() {
        return new RunOutcome(RunStatus.SUCCEEDED, null, null);
    }

    public static RunOutcome failed(String errorCode, String errorMessage) {
        return new RunOutcome(RunStatus.FAILED, errorCode, errorMessage);
    }
}
