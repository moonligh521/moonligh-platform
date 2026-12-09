package com.moonligh.consult.framework.runtime.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class AggregateTypesTest {

    @Test
    void rejectsDocumentIntegerCodes() {
        assertThrows(IllegalArgumentException.class, () -> AggregateTypes.requireKnown("1"));
        assertThrows(IllegalArgumentException.class, () -> new AggregateRef("1", "id", "t1", "o1"));
    }

    @Test
    void acceptsRegisteredStringTypes() {
        AggregateRef ref = new AggregateRef(AggregateTypes.DRAFT, "task-1", "tenant-a", "owner-1");
        assertEquals(AggregateTypes.DRAFT, ref.aggregateType());
    }
}
