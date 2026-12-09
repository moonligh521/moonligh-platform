package com.moonligh.consult.framework.runtime.execution;

import com.moonligh.consult.framework.runtime.contract.ExecutionContext;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public interface ExecutionTracePort {

    ExecutionContext startRun(StartRunCommand command);

    SpanHandle startSpan(ExecutionContext context, StartSpanCommand command);

    void finishSpan(SpanHandle span, SpanOutcome outcome);

    void finishRun(ExecutionContext context, RunOutcome outcome);

    void recordArtifact(ExecutionContext context, ArtifactReceipt artifact);

    Optional<ExecutionRunView> findByIdempotencyKey(String tenantId, String aggregateType, String key);

    Optional<ExecutionRunView> findByRunId(String runId);

    /** 按聚合查询；失败返回空列表，不得抛向业务。 */
    default List<ExecutionRunView> findByAggregate(String tenantId, String aggregateType, String aggregateId) {
        return List.of();
    }

    default void recordPromptManifest(ExecutionContext context, PromptManifestReceipt manifest) {}

    default <T> T inSpan(ExecutionContext context, StartSpanCommand command, Supplier<T> body) {
        SpanHandle span = startSpan(context, command);
        try {
            T result = body.get();
            try {
                finishSpan(span, SpanOutcome.succeeded());
            } catch (RuntimeException observationFailure) {
                // 观测失败不得覆盖业务返回值。
            }
            return result;
        } catch (RuntimeException businessFailure) {
            try {
                finishSpan(span, SpanOutcome.failed(businessFailure.getClass().getSimpleName()));
            } catch (RuntimeException observationFailure) {
                // 观测失败不得替换业务异常。
            }
            throw businessFailure;
        }
    }
}
