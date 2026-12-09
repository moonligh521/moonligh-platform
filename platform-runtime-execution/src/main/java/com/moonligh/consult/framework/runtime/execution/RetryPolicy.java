package com.moonligh.consult.framework.runtime.execution;

import java.util.Set;

public record RetryPolicy(int maxAttempts, long backoffMillis, Set<String> retryableErrorCodes) {

    public RetryPolicy {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be >= 1");
        }
        retryableErrorCodes = retryableErrorCodes == null ? Set.of() : Set.copyOf(retryableErrorCodes);
    }

    public boolean shouldRetry(String errorCode, int attemptNo) {
        if (attemptNo >= maxAttempts) {
            return false;
        }
        return errorCode != null && retryableErrorCodes.contains(errorCode);
    }
}
