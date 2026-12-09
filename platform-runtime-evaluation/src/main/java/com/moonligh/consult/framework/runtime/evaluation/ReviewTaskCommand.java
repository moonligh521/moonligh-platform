package com.moonligh.consult.framework.runtime.evaluation;

import com.moonligh.consult.framework.runtime.contract.AggregateRef;

public record ReviewTaskCommand(
        AggregateRef aggregate,
        String runId,
        ReviewDecisionType decisionType,
        String objectRef,
        String objectHash,
        String assignee) {}
