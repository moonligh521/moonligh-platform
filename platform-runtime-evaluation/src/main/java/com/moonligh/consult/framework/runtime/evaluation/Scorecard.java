package com.moonligh.consult.framework.runtime.evaluation;

import java.util.List;

public record Scorecard(String scorecardCode, String name, String stageCode, List<String> dimensions) {

    public Scorecard {
        if (scorecardCode == null || scorecardCode.isBlank()) {
            throw new IllegalArgumentException("scorecardCode is required");
        }
        dimensions = dimensions == null ? List.of() : List.copyOf(dimensions);
    }
}
