package com.moonligh.consult.framework.runtime.evaluation;

import java.util.Map;

/** 评测样本定位。documentTypeCode 只是标签，禁止用 offset+整数 checkpoint。 */
public record EvaluationCaseRef(
        String suiteCode, String caseId, String version, Map<String, String> labels) {

    public EvaluationCaseRef {
        if (suiteCode == null || suiteCode.isBlank()) {
            throw new IllegalArgumentException("suiteCode is required");
        }
        labels = labels == null ? Map.of() : Map.copyOf(labels);
    }
}
