package com.moonligh.consult.framework.runtime.execution;

import com.moonligh.consult.framework.runtime.contract.AggregateRef;
import com.moonligh.consult.framework.runtime.contract.ExecutionContext;
import com.moonligh.consult.framework.runtime.contract.RunStatus;
import com.moonligh.consult.framework.runtime.contract.SpanStatus;
import com.moonligh.consult.framework.runtime.contract.StageCodeRegistry;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public final class InMemoryExecutionTracePort implements ExecutionTracePort {

    private final Map<String, RunState> runs = new ConcurrentHashMap<>();
    private final Map<String, String> idempotencyIndex = new ConcurrentHashMap<>();
    private final AtomicBoolean failNextSpanWrite = new AtomicBoolean(false);

    public void failNextSpanWrite() {
        failNextSpanWrite.set(true);
    }

    @Override
    public ExecutionContext startRun(StartRunCommand command) {
        AggregateRef aggregate = command.aggregate();
        if (aggregate == null) {
            throw new IllegalArgumentException("aggregate is required");
        }
        if (command.stageCode() != null && !command.stageCode().isBlank()) {
            StageCodeRegistry.requireKnown(command.stageCode());
        }
        String key = idempotencyKey(aggregate, command.idempotencyKey());
        if (key != null) {
            String runId = idempotencyIndex.computeIfAbsent(key, ignored -> firstNonBlank(command.runId(), newId()));
            return runs.computeIfAbsent(runId, id -> newRun(command, id)).context;
        }
        String runId = firstNonBlank(command.runId(), newId());
        return runs.computeIfAbsent(runId, id -> newRun(command, id)).context;
    }

    @Override
    public SpanHandle startSpan(ExecutionContext context, StartSpanCommand command) {
        RunState run = requireRun(context);
        StageCodeRegistry.requireKnown(command.stageCode());
        int sequence = run.sequence.incrementAndGet();
        String spanId = newId();
        SpanHandle handle = new SpanHandle(
                spanId,
                context.runId(),
                command.parentSpanId(),
                sequence,
                command.stageCode(),
                SpanStatus.STARTED,
                context);
        run.spans.add(handle);
        return handle;
    }

    @Override
    public void finishSpan(SpanHandle span, SpanOutcome outcome) {
        if (failNextSpanWrite.compareAndSet(true, false)) {
            throw new IllegalStateException("simulated observation outage");
        }
        RunState run = runs.get(span.runId());
        if (run == null) {
            return;
        }
        SpanHandle updated = new SpanHandle(
                span.spanId(),
                span.runId(),
                span.parentSpanId(),
                span.sequence(),
                span.stageCode(),
                outcome == null ? SpanStatus.SUCCEEDED : outcome.status(),
                span.context());
        run.replaceSpan(span.spanId(), updated);
    }

    @Override
    public void finishRun(ExecutionContext context, RunOutcome outcome) {
        RunState run = requireRun(context);
        run.status = outcome == null ? RunStatus.SUCCEEDED : outcome.status();
        run.errorCode = outcome == null ? null : outcome.errorCode();
    }

    @Override
    public void recordArtifact(ExecutionContext context, ArtifactReceipt artifact) {
        requireRun(context).artifacts.add(artifact);
    }

    @Override
    public Optional<ExecutionRunView> findByIdempotencyKey(String tenantId, String aggregateType, String key) {
        String indexed = idempotencyIndex.get(idempotencyKey(tenantId, aggregateType, key));
        if (indexed == null) {
            return Optional.empty();
        }
        return findByRunId(indexed);
    }

    @Override
    public Optional<ExecutionRunView> findByRunId(String runId) {
        RunState run = runs.get(runId);
        if (run == null) {
            return Optional.empty();
        }
        return Optional.of(new ExecutionRunView(run.context, run.status, 1, List.copyOf(run.spans)));
    }

    @Override
    public List<ExecutionRunView> findByAggregate(String tenantId, String aggregateType, String aggregateId) {
        if (blank(tenantId) || blank(aggregateType) || blank(aggregateId)) {
            return List.of();
        }
        return runs.values().stream()
                .filter(run -> run.context.aggregate() != null
                        && tenantId.equals(run.context.aggregate().tenantId())
                        && aggregateType.equals(run.context.aggregate().aggregateType())
                        && aggregateId.equals(run.context.aggregate().aggregateId()))
                .map(run -> new ExecutionRunView(run.context, run.status, 1, List.copyOf(run.spans)))
                .toList();
    }

    private RunState newRun(StartRunCommand command, String runId) {
        String traceId = blank(command.traceId()) ? newId() : command.traceId();
        ExecutionContext context = new ExecutionContext(
                command.aggregate(),
                runId,
                traceId,
                command.parentRunId(),
                command.stageCode(),
                command.releaseBundleId(),
                command.deadlineAt(),
                command.idempotencyKey());
        return new RunState(context);
    }

    private RunState requireRun(ExecutionContext context) {
        if (context == null || blank(context.runId())) {
            throw new IllegalArgumentException("run context is required");
        }
        RunState run = runs.get(context.runId());
        if (run == null) {
            throw new IllegalArgumentException("unknown runId: " + context.runId());
        }
        return run;
    }

    private static String idempotencyKey(AggregateRef aggregate, String idempotencyKey) {
        return idempotencyKey(aggregate.tenantId(), aggregate.aggregateType(), idempotencyKey);
    }

    private static String idempotencyKey(String tenantId, String aggregateType, String idempotencyKey) {
        if (blank(idempotencyKey)) {
            return null;
        }
        return tenantId + '\0' + aggregateType + '\0' + idempotencyKey;
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static String firstNonBlank(String preferred, String fallback) {
        return blank(preferred) ? fallback : preferred;
    }

    private static String newId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private static final class RunState {
        private final ExecutionContext context;
        private final AtomicInteger sequence = new AtomicInteger();
        private final CopyOnWriteArrayList<SpanHandle> spans = new CopyOnWriteArrayList<>();
        private final List<ArtifactReceipt> artifacts = new CopyOnWriteArrayList<>();
        private volatile RunStatus status = RunStatus.RUNNING;
        private volatile String errorCode;

        private RunState(ExecutionContext context) {
            this.context = context;
        }

        private void replaceSpan(String spanId, SpanHandle updated) {
            for (int i = 0; i < spans.size(); i++) {
                if (spanId.equals(spans.get(i).spanId())) {
                    spans.set(i, updated);
                    return;
                }
            }
            spans.add(updated);
        }
    }
}
