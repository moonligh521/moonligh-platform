package com.moonligh.consult.framework.runtime.contract;

import java.util.Set;

/** 领域注册的聚合类型。禁止用文书整数码。 */
public final class AggregateTypes {

    public static final String CASE_ANALYSIS = "CASE_ANALYSIS";
    public static final String DRAFT = "DRAFT";
    public static final String AVATAR = "AVATAR";
    public static final String CONTRACT_REVIEW = "CONTRACT_REVIEW";

    private static final Set<String> KNOWN =
            Set.of(CASE_ANALYSIS, DRAFT, AVATAR, CONTRACT_REVIEW);

    private AggregateTypes() {}

    public static void requireKnown(String aggregateType) {
        if (aggregateType == null || !KNOWN.contains(aggregateType)) {
            throw new IllegalArgumentException("unknown aggregateType: " + aggregateType);
        }
    }
}
