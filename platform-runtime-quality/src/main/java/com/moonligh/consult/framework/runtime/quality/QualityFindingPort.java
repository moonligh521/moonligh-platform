package com.moonligh.consult.framework.runtime.quality;

import com.moonligh.consult.framework.runtime.contract.AggregateRef;
import java.util.List;

/** 旁路质量收据。失败不得抛向领域。 */
public interface QualityFindingPort {

    void record(String runId, AggregateRef aggregate, List<QualityFinding> findings);

    List<QualityFinding> findByRunId(String runId);
}
