package com.moonligh.consult.framework.runtime.evaluation;

import java.util.UUID;

/** 旁路评测执行器：只记分，不调用 EligibilityPolicy。 */
public final class InMemoryEvaluationRunner implements EvaluationRunner {

    private final EvaluationPort port;

    public InMemoryEvaluationRunner(EvaluationPort port) {
        this.port = port;
    }

    @Override
    public EvaluationRunResult execute(EvaluationRequest request) {
        if (request == null || request.caseRef() == null) {
            return new EvaluationRunResult(null, "SKIPPED", null);
        }
        String id = UUID.randomUUID().toString().replace("-", "");
        EvaluationRun run = new EvaluationRun(
                id,
                request.runId(),
                request.aggregate(),
                request.capabilityCode(),
                request.stageCode(),
                request.documentTypeCode(),
                null,
                request.caseRef().suiteCode(),
                request.caseRef().caseId(),
                request.scorecardCode(),
                "{}",
                "SCORED");
        try {
            port.record(run);
        } catch (RuntimeException observationFailure) {
            return new EvaluationRunResult(id, "FAILED", null);
        }
        return new EvaluationRunResult(id, "SCORED", "{}");
    }
}
