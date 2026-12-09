package com.moonligh.consult.framework.runtime.evaluation;

public record ReviewDecision(
        String decisionId,
        String taskId,
        ReviewDecisionType decisionType,
        String decision,
        String reviewer,
        String reason,
        String objectHash) {}
