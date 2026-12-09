package com.moonligh.consult.framework.runtime.governance;

/** 按 capability 阈值熔断，不读取模型配置。 */
public final class ReleaseCircuitBreaker {

    public String trippedMetric(CapabilityMetrics metrics, CircuitBreakerThresholds thresholds) {
        if (metrics == null || thresholds == null) {
            return null;
        }
        if (!eq(metrics.capabilityCode(), thresholds.capabilityCode())) {
            throw new IllegalArgumentException("capabilityCode mismatch");
        }
        if (metrics.fatalLeakRate() > thresholds.maxFatalLeakRate()) {
            return "FATAL_LEAK";
        }
        if (metrics.toolFailureRate() > thresholds.maxToolFailureRate()) {
            return "TOOL_FAILURE";
        }
        if (metrics.humanReturnRate() > thresholds.maxHumanReturnRate()) {
            return "HUMAN_RETURN";
        }
        if (metrics.blockSurgeRate() > thresholds.maxBlockSurgeRate()) {
            return "BLOCK_SURGE";
        }
        return null;
    }

    private static boolean eq(String left, String right) {
        return left == null ? right == null : left.equals(right);
    }
}
