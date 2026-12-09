package com.moonligh.consult.framework.runtime.contract;

public record AggregateRef(String aggregateType, String aggregateId, String tenantId, String ownerId) {

    public AggregateRef {
        AggregateTypes.requireKnown(aggregateType);
        if (aggregateId == null || aggregateId.isBlank()) {
            throw new IllegalArgumentException("aggregateId is required");
        }
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalArgumentException("tenantId is required");
        }
    }
}
