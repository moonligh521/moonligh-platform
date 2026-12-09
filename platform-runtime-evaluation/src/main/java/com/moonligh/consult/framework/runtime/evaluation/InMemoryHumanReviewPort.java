package com.moonligh.consult.framework.runtime.evaluation;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryHumanReviewPort implements HumanReviewPort {

    private final Map<String, HumanReviewTask> tasks = new ConcurrentHashMap<>();
    private final Map<String, ReviewDecision> decisions = new ConcurrentHashMap<>();

    @Override
    public HumanReviewTask create(ReviewTaskCommand command) {
        if (command == null || command.decisionType() == null) {
            throw new IllegalArgumentException("decisionType is required");
        }
        String id = UUID.randomUUID().toString().replace("-", "");
        HumanReviewTask task = new HumanReviewTask(
                id,
                command.aggregate(),
                command.runId(),
                command.decisionType(),
                command.objectRef(),
                command.objectHash(),
                "OPEN",
                command.assignee());
        tasks.put(id, task);
        return task;
    }

    @Override
    public ReviewDecision decide(ReviewDecisionCommand command) {
        if (command == null || command.decisionType() == null) {
            throw new IllegalArgumentException("decisionType is required");
        }
        HumanReviewTask task = tasks.get(command.taskId());
        if (task == null) {
            throw new IllegalArgumentException("unknown review task");
        }
        if (task.decisionType() != command.decisionType()) {
            throw new IllegalArgumentException(
                    "decisionType mismatch: task=" + task.decisionType() + " command=" + command.decisionType());
        }
        ReviewDecision decision = new ReviewDecision(
                UUID.randomUUID().toString().replace("-", ""),
                task.taskId(),
                command.decisionType(),
                command.decision(),
                command.reviewer(),
                command.reason(),
                task.objectHash());
        decisions.put(decision.decisionId(), decision);
        tasks.put(
                task.taskId(),
                new HumanReviewTask(
                        task.taskId(),
                        task.aggregate(),
                        task.runId(),
                        task.decisionType(),
                        task.objectRef(),
                        task.objectHash(),
                        "DECIDED",
                        task.assignee()));
        return decision;
    }
}
