package com.moonligh.consult.framework.runtime.evaluation;

import com.moonligh.consult.framework.runtime.contract.AggregateRef;

/** 旁路评测 Run。scoreJson 不进入当前业务 EligibilityPolicy。 */
public record EvaluationRun(
        String evaluationId,
        String runId,
        AggregateRef aggregate,
        String capabilityCode,
        String stageCode,
        String documentTypeCode,
        String releaseBundleId,
        String suiteCode,
        String caseId,
        String scorecardCode,
        String scoreJson,
        String status) {}
