package com.moonligh.consult.framework.runtime.evaluation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.moonligh.consult.framework.runtime.contract.AggregateRef;
import com.moonligh.consult.framework.runtime.contract.AggregateTypes;
import com.moonligh.consult.framework.runtime.quality.EligibilityDecision;
import com.moonligh.consult.framework.runtime.quality.EligibilityPolicy;
import com.moonligh.consult.framework.runtime.quality.FindingSeverity;
import com.moonligh.consult.framework.runtime.quality.QualityFinding;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EvaluationAndReviewTest {

    @Test
    void eighthDocumentTypeIsALabelNotAnIntegerCheckpoint() {
        EvaluationCaseRef ref = new EvaluationCaseRef(
                "draft-gold",
                "case-8",
                "v1",
                Map.of("document_type_code", "TYPE_08", "stage_code", EvaluationStageCodes.DRAFT_BODY));
        assertEquals("TYPE_08", ref.labels().get("document_type_code"));
        assertEquals(EvaluationStageCodes.DRAFT_BODY, ref.labels().get("stage_code"));
    }

    @Test
    void evaluationScoreDoesNotChangeEligibility() {
        InMemoryEvaluationPort port = new InMemoryEvaluationPort();
        InMemoryEvaluationRunner runner = new InMemoryEvaluationRunner(port);
        EvaluationRunResult scored = runner.execute(new EvaluationRequest(
                aggregate(),
                "run-1",
                "DRAFT",
                EvaluationStageCodes.DRAFT_BODY,
                "TYPE_08",
                new EvaluationCaseRef("draft-gold", "case-8", "v1", Map.of("document_type_code", "TYPE_08")),
                "draft-scorecard"));
        assertEquals("SCORED", scored.status());
        EligibilityPolicy<String> policy =
                (ctx, findings) -> findings.stream().anyMatch(item -> item.severity() == FindingSeverity.BLOCK)
                        ? EligibilityDecision.block("BLOCKED")
                        : EligibilityDecision.allow("ELIGIBLE");
        EligibilityDecision decision = policy.evaluate(
                scored.scoreJson(), List.of(new QualityFinding("f1", "OK", FindingSeverity.PASS, null, null, Map.of(), "v1")));
        assertTrue(decision.eligible());
    }

    @Test
    void reviewDecisionTypesAreNotInterchangeable() {
        InMemoryHumanReviewPort reviews = new InMemoryHumanReviewPort();
        HumanReviewTask task = reviews.create(new ReviewTaskCommand(
                aggregate(),
                "run-1",
                ReviewDecisionType.QUALITY_SAMPLE,
                "obj://sample",
                "hash-1",
                "lawyer-1"));
        ReviewDecision sample = reviews.decide(new ReviewDecisionCommand(
                task.taskId(), ReviewDecisionType.QUALITY_SAMPLE, "APPROVED", "lawyer-1", "sample ok"));
        assertEquals(ReviewDecisionType.QUALITY_SAMPLE, sample.decisionType());
        assertNotEquals(ReviewDecisionType.RELEASE_APPROVAL, sample.decisionType());
        assertThrows(
                IllegalArgumentException.class,
                () -> reviews.decide(new ReviewDecisionCommand(
                        task.taskId(),
                        ReviewDecisionType.RELEASE_APPROVAL,
                        "APPROVED",
                        "lawyer-1",
                        "cannot reuse quality sample as release")));
        assertNotNull(ReviewDecisionType.EXTERNAL_SIGNOFF);
        assertNotNull(ReviewDecisionType.BUSINESS_CONFIRMATION);
    }

    @Test
    void evaluationOutageReturnsFailedWithoutThrowingToCaller() {
        InMemoryEvaluationPort port = new InMemoryEvaluationPort();
        port.failNextWrite();
        InMemoryEvaluationRunner runner = new InMemoryEvaluationRunner(port);
        EvaluationRunResult result = runner.execute(new EvaluationRequest(
                aggregate(),
                "run-1",
                "CASE_ANALYSIS",
                EvaluationStageCodes.ANALYSIS_SYNC,
                null,
                new EvaluationCaseRef("case-gold", "s1", "v1", Map.of()),
                "lawyer-6d"));
        assertEquals("FAILED", result.status());
    }

    private static AggregateRef aggregate() {
        return new AggregateRef(AggregateTypes.DRAFT, "task-1", "tenant-a", "owner-1");
    }
}
