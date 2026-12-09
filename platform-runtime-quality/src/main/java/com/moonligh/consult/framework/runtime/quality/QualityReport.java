package com.moonligh.consult.framework.runtime.quality;

import java.util.List;

public record QualityReport(String runId, List<QualityFinding> findings, QualityOutcome outcome) {

    public QualityReport {
        if (runId == null || runId.isBlank()) {
            throw new IllegalArgumentException("runId is required");
        }
        findings = findings == null ? List.of() : List.copyOf(findings);
        if (outcome == null) {
            outcome = derive(findings);
        }
    }

    public static QualityOutcome derive(List<QualityFinding> findings) {
        if (findings == null || findings.isEmpty()) {
            return QualityOutcome.PASS;
        }
        boolean warn = false;
        for (QualityFinding finding : findings) {
            if (finding.severity() == FindingSeverity.BLOCK) {
                return QualityOutcome.BLOCK;
            }
            if (finding.severity() == FindingSeverity.WARN) {
                warn = true;
            }
        }
        return warn ? QualityOutcome.WARN : QualityOutcome.PASS;
    }
}
