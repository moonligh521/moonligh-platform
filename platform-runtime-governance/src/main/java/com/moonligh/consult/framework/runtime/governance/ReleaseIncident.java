package com.moonligh.consult.framework.runtime.governance;

public record ReleaseIncident(
        String incidentId,
        String bundleId,
        String capabilityCode,
        String metricCode,
        String status,
        String reason) {}
