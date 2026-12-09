package com.moonligh.consult.framework.runtime.evaluation;

import java.util.List;
import java.util.Optional;

/** 旁路评测落库。失败不得抛向领域，不得写入 EligibilityPolicy。 */
public interface EvaluationPort {

    void record(EvaluationRun run);

    Optional<EvaluationRun> findById(String evaluationId);

    List<EvaluationRun> findByAggregate(String tenantId, String aggregateType, String aggregateId);
}
