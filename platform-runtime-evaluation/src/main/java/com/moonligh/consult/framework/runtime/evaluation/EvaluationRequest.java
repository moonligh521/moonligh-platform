package com.moonligh.consult.framework.runtime.evaluation;

import com.moonligh.consult.framework.runtime.contract.AggregateRef;

public record EvaluationRequest(
        AggregateRef aggregate,
        String runId,
        String capabilityCode,
        String stageCode,
        String documentTypeCode,
        EvaluationCaseRef caseRef,
        String scorecardCode) {}
