package com.moonligh.consult.framework.runtime.evaluation;

import com.moonligh.consult.framework.runtime.contract.AggregateRef;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public final class InMemoryEvaluationPort implements EvaluationPort {

    private final Map<String, EvaluationRun> byId = new ConcurrentHashMap<>();
    private final AtomicBoolean failNext = new AtomicBoolean(false);

    public void failNextWrite() {
        failNext.set(true);
    }

    @Override
    public void record(EvaluationRun run) {
        if (failNext.compareAndSet(true, false)) {
            throw new IllegalStateException("simulated evaluation observation outage");
        }
        if (run == null) {
            return;
        }
        String id = hasText(run.evaluationId()) ? run.evaluationId() : newId();
        byId.put(id, withId(run, id));
    }

    @Override
    public Optional<EvaluationRun> findById(String evaluationId) {
        return Optional.ofNullable(byId.get(evaluationId));
    }

    @Override
    public List<EvaluationRun> findByAggregate(String tenantId, String aggregateType, String aggregateId) {
        List<EvaluationRun> matches = new ArrayList<>();
        for (EvaluationRun run : byId.values()) {
            AggregateRef aggregate = run.aggregate();
            if (aggregate == null) {
                continue;
            }
            if (eq(tenantId, aggregate.tenantId())
                    && eq(aggregateType, aggregate.aggregateType())
                    && eq(aggregateId, aggregate.aggregateId())) {
                matches.add(run);
            }
        }
        return List.copyOf(matches);
    }

    private static EvaluationRun withId(EvaluationRun run, String id) {
        return new EvaluationRun(
                id,
                run.runId(),
                run.aggregate(),
                run.capabilityCode(),
                run.stageCode(),
                run.documentTypeCode(),
                run.releaseBundleId(),
                run.suiteCode(),
                run.caseId(),
                run.scorecardCode(),
                run.scoreJson(),
                run.status() == null ? "PENDING" : run.status());
    }

    private static boolean eq(String left, String right) {
        return left == null ? right == null : left.equals(right);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String newId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
