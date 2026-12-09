package com.moonligh.consult.framework.runtime.quality;

import java.util.Map;

public record QualityFinding(
        String findingId,
        String ruleId,
        FindingSeverity severity,
        String evidenceRef,
        String repairTarget,
        Map<String, Object> detail,
        String ruleVersion) {

    public QualityFinding {
        if (ruleId == null || ruleId.isBlank()) {
            throw new IllegalArgumentException("ruleId is required");
        }
        if (severity == null) {
            throw new IllegalArgumentException("severity is required");
        }
        detail = detail == null ? Map.of() : Map.copyOf(detail);
    }
}
