package com.moonligh.consult.framework.runtime.evaluation;

import com.moonligh.consult.framework.runtime.contract.AggregateRef;

public record HumanReviewTask(
        String taskId,
        AggregateRef aggregate,
        String runId,
        ReviewDecisionType decisionType,
        String objectRef,
        String objectHash,
        String status,
        String assignee) {}
