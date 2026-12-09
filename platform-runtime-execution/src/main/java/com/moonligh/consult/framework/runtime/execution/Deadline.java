package com.moonligh.consult.framework.runtime.execution;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

/** 绝对截止时间。只允许把 remainingMillis 传给模型/工具客户端，禁止按 span 均分总时长。 */
public final class Deadline {

    private final Instant deadlineAt;

    public Deadline(Instant deadlineAt) {
        this.deadlineAt = Objects.requireNonNull(deadlineAt, "deadlineAt");
    }

    public Instant deadlineAt() {
        return deadlineAt;
    }

    public long remainingMillis(Clock clock) {
        Clock resolved = clock == null ? Clock.systemUTC() : clock;
        return Math.max(0L, deadlineAt.toEpochMilli() - resolved.instant().toEpochMilli());
    }
}
