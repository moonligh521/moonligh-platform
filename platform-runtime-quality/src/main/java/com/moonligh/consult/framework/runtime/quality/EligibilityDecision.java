package com.moonligh.consult.framework.runtime.quality;

public record EligibilityDecision(boolean eligible, String blockedCode, String status) {

    public static EligibilityDecision allow(String status) {
        return new EligibilityDecision(true, null, status == null ? "ELIGIBLE" : status);
    }

    public static EligibilityDecision block(String blockedCode) {
        return new EligibilityDecision(false, blockedCode, "BLOCKED");
    }
}
