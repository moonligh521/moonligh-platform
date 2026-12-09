package com.moonligh.consult.framework.runtime.governance;

public record CapabilityMetrics(
        String capabilityCode,
        double fatalLeakRate,
        double toolFailureRate,
        double humanReturnRate,
        double blockSurgeRate) {}
