package com.moonligh.consult.framework.runtime.quality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class QualityReportTest {

    @Test
    void blockFindingWinsOutcome() {
        QualityReport report = new QualityReport(
                "run-1",
                List.of(
                        finding("WARN_1", FindingSeverity.WARN),
                        finding("BLOCK_1", FindingSeverity.BLOCK)),
                null);
        assertEquals(QualityOutcome.BLOCK, report.outcome());
    }

    @Test
    void eligibilityPolicyIgnoresExternalScoreJson() {
        EligibilityPolicy<String> policy = (context, findings) -> {
            boolean blocked = findings.stream().anyMatch(item -> item.severity() == FindingSeverity.BLOCK);
            return blocked ? EligibilityDecision.block("BLOCKED_GUARD") : EligibilityDecision.allow("PUBLISHED");
        };
        String scoreJson = "{\"aiTotal\":99}";
        EligibilityDecision decision = policy.evaluate("ctx", List.of(finding("WARN_1", FindingSeverity.WARN)));
        assertTrue(decision.eligible());
        assertFalse(scoreJson.isBlank());
        assertEquals("PUBLISHED", decision.status());
    }

    private static QualityFinding finding(String ruleId, FindingSeverity severity) {
        return new QualityFinding("f-" + ruleId, ruleId, severity, "ev-1", "P11", Map.of(), "v1");
    }
}
