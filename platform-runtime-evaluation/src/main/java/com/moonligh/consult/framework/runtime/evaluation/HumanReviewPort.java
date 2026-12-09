package com.moonligh.consult.framework.runtime.evaluation;

public interface HumanReviewPort {

    HumanReviewTask create(ReviewTaskCommand command);

    ReviewDecision decide(ReviewDecisionCommand command);
}
