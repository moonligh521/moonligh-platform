package com.moonligh.consult.framework.runtime.contract;

import java.util.List;

/** 节点输入快照，解释一次 Run 看到了哪些对象、为何截断。 */
public record ContextSnapshot(
        String runId,
        List<SourceRef> inputObjectRefs,
        List<String> ordering,
        String truncationReason,
        Integer tokenBudget,
        String snapshotHash) {

    public ContextSnapshot {
        inputObjectRefs = inputObjectRefs == null ? List.of() : List.copyOf(inputObjectRefs);
        ordering = ordering == null ? List.of() : List.copyOf(ordering);
    }
}
