package com.moonligh.consult.framework.runtime.quality;

import java.util.List;

/**
 * 领域实现发布资格。平台只保存 Finding 收据，不得把 Gold/AI Judge 分数传入本接口。
 */
@FunctionalInterface
public interface EligibilityPolicy<C> {

    EligibilityDecision evaluate(C context, List<QualityFinding> findings);
}
