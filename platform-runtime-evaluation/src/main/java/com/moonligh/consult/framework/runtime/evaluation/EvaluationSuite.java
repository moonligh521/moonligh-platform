package com.moonligh.consult.framework.runtime.evaluation;

import java.util.List;

public record EvaluationSuite(String suiteCode, String name, List<EvaluationCase> cases) {

    public EvaluationSuite {
        if (suiteCode == null || suiteCode.isBlank()) {
            throw new IllegalArgumentException("suiteCode is required");
        }
        cases = cases == null ? List.of() : List.copyOf(cases);
    }
}
