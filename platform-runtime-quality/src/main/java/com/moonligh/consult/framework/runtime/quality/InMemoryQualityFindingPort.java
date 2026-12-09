package com.moonligh.consult.framework.runtime.quality;

import com.moonligh.consult.framework.runtime.contract.AggregateRef;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

public final class InMemoryQualityFindingPort implements QualityFindingPort {

    private final Map<String, List<QualityFinding>> byRun = new ConcurrentHashMap<>();
    private final AtomicBoolean failNext = new AtomicBoolean(false);

    public void failNextWrite() {
        failNext.set(true);
    }

    @Override
    public void record(String runId, AggregateRef aggregate, List<QualityFinding> findings) {
        if (failNext.compareAndSet(true, false)) {
            throw new IllegalStateException("simulated quality observation outage");
        }
        if (runId == null || runId.isBlank() || findings == null || findings.isEmpty()) {
            return;
        }
        List<QualityFinding> stored = byRun.computeIfAbsent(runId, ignored -> new CopyOnWriteArrayList<>());
        for (QualityFinding finding : findings) {
            stored.add(withId(finding));
        }
    }

    @Override
    public List<QualityFinding> findByRunId(String runId) {
        return List.copyOf(byRun.getOrDefault(runId, List.of()));
    }

    private static QualityFinding withId(QualityFinding finding) {
        if (finding.findingId() != null && !finding.findingId().isBlank()) {
            return finding;
        }
        return new QualityFinding(
                UUID.randomUUID().toString().replace("-", ""),
                finding.ruleId(),
                finding.severity(),
                finding.evidenceRef(),
                finding.repairTarget(),
                finding.detail(),
                finding.ruleVersion());
    }
}
