package com.moonligh.consult.framework.runtime.governance;

/** 熔断阈值按 capability 配置，禁止用模型名决定。 */
public record CircuitBreakerThresholds(
        String capabilityCode,
        double maxFatalLeakRate,
        double maxToolFailureRate,
        double maxHumanReturnRate,
        double maxBlockSurgeRate) {}
