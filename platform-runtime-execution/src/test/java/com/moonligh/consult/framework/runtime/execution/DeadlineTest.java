package com.moonligh.consult.framework.runtime.execution;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class DeadlineTest {

    @Test
    void remainingMillisNeverGoesNegative() {
        Instant deadlineAt = Instant.parse("2026-09-11T03:00:00Z");
        Deadline deadline = new Deadline(deadlineAt);
        Clock after = Clock.fixed(deadlineAt.plusSeconds(30), ZoneOffset.UTC);
        assertEquals(0L, deadline.remainingMillis(after));
    }

    @Test
    void remainingMillisUsesTheSameAbsoluteDeadline() {
        Instant deadlineAt = Instant.parse("2026-09-11T03:00:00Z");
        Deadline deadline = new Deadline(deadlineAt);
        Clock now = Clock.fixed(deadlineAt.minusSeconds(12), ZoneOffset.UTC);
        assertEquals(12_000L, deadline.remainingMillis(now));
        assertEquals(deadlineAt, deadline.deadlineAt());
    }
}
