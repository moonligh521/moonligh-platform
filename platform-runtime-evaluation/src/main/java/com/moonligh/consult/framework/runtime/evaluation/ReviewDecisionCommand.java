package com.moonligh.consult.framework.runtime.evaluation;

public record ReviewDecisionCommand(
        String taskId, ReviewDecisionType decisionType, String decision, String reviewer, String reason) {}
