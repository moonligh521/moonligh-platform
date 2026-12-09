package com.moonligh.consult.framework.runtime.governance;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public final class InMemoryReleaseGovernance implements ReleaseGovernancePort {

    private final Map<String, ReleaseBundle> bundles = new ConcurrentHashMap<>();
    private final Map<String, List<ReleaseApproval>> approvals = new ConcurrentHashMap<>();
    private final Map<String, RolloutRule> rollouts = new ConcurrentHashMap<>();
    private final Map<String, String> frozenRuns = new ConcurrentHashMap<>();
    private final FeatureRolloutPolicy rolloutPolicy = new FeatureRolloutPolicy();
    private final ReleaseCircuitBreaker circuitBreaker = new ReleaseCircuitBreaker();

    @Override
    public ReleaseBundle create(CreateBundleCommand command) {
        if (command == null || command.capabilityCode() == null || command.capabilityCode().isBlank()) {
            throw new IllegalArgumentException("capabilityCode is required");
        }
        String id = newId();
        String hash = bundleHash(command);
        ReleaseBundle bundle = new ReleaseBundle(
                new ReleaseBundleRef(id, hash, command.version()),
                command.tenantId() == null ? "demo-tenant" : command.tenantId(),
                command.capabilityCode(),
                command.components(),
                command.evaluationReportRef(),
                command.evaluationReportHash(),
                ReleaseStatus.DRAFT,
                Instant.now());
        bundles.put(id, bundle);
        return bundle;
    }

    @Override
    public ReleaseBundle submitForReview(String bundleId) {
        ReleaseBundle bundle = require(bundleId);
        requireStatus(bundle, ReleaseStatus.DRAFT);
        return put(bundle.withStatus(ReleaseStatus.REVIEWING));
    }

    @Override
    public ReleaseApproval approve(String bundleId, String reviewer, String reportHash, String reason) {
        ReleaseBundle bundle = require(bundleId);
        requireStatus(bundle, ReleaseStatus.REVIEWING);
        if (reviewer == null || reviewer.isBlank()) {
            throw new IllegalArgumentException("reviewer is required");
        }
        if (bundle.evaluationReportHash() == null
                || !bundle.evaluationReportHash().equals(reportHash)) {
            throw new IllegalArgumentException("evaluation report hash mismatch");
        }
        List<ReleaseApproval> existing = approvals.computeIfAbsent(bundleId, ignored -> new CopyOnWriteArrayList<>());
        for (ReleaseApproval approval : existing) {
            if ("APPROVE".equals(approval.decision()) && reviewer.equals(approval.reviewer())) {
                throw new IllegalArgumentException("approver must be a different account");
            }
        }
        ReleaseApproval approval = new ReleaseApproval(newId(), bundleId, "APPROVE", reviewer, reason, reportHash);
        existing.add(approval);
        if (distinctApprovers(existing) >= 2) {
            put(bundle.withStatus(ReleaseStatus.APPROVED));
        }
        return approval;
    }

    @Override
    public ReleaseBundle reject(String bundleId, String reviewer, String reason) {
        ReleaseBundle bundle = require(bundleId);
        requireStatus(bundle, ReleaseStatus.REVIEWING);
        approvals.computeIfAbsent(bundleId, ignored -> new CopyOnWriteArrayList<>())
                .add(new ReleaseApproval(newId(), bundleId, "REJECT", reviewer, reason, bundle.evaluationReportHash()));
        return put(bundle.withStatus(ReleaseStatus.REJECTED));
    }

    @Override
    public ReleaseBundle startCanary(String bundleId, RolloutRule rule) {
        ReleaseBundle bundle = require(bundleId);
        requireStatus(bundle, ReleaseStatus.APPROVED);
        if (rule != null) {
            rollouts.put(bundleId, rule);
        }
        return put(bundle.withStatus(ReleaseStatus.CANARY));
    }

    @Override
    public ReleaseBundle publish(String bundleId) {
        ReleaseBundle bundle = require(bundleId);
        if (bundle.status() != ReleaseStatus.APPROVED && bundle.status() != ReleaseStatus.CANARY) {
            throw new IllegalStateException("cannot publish from " + bundle.status());
        }
        return put(bundle.withStatus(ReleaseStatus.PUBLISHED));
    }

    @Override
    public ReleaseBundle suspend(String bundleId, String reason) {
        ReleaseBundle bundle = require(bundleId);
        if (bundle.status() == ReleaseStatus.REJECTED
                || bundle.status() == ReleaseStatus.RETIRED
                || bundle.status() == ReleaseStatus.ROLLED_BACK) {
            throw new IllegalStateException("cannot suspend from " + bundle.status());
        }
        return put(bundle.withStatus(ReleaseStatus.SUSPENDED));
    }

    @Override
    public ReleaseBundle rollback(String bundleId) {
        ReleaseBundle bundle = require(bundleId);
        if (bundle.status() != ReleaseStatus.PUBLISHED && bundle.status() != ReleaseStatus.SUSPENDED) {
            throw new IllegalStateException("cannot rollback from " + bundle.status());
        }
        return put(bundle.withStatus(ReleaseStatus.ROLLED_BACK));
    }

    @Override
    public ReleaseBundle retire(String bundleId) {
        ReleaseBundle bundle = require(bundleId);
        if (bundle.status() != ReleaseStatus.PUBLISHED && bundle.status() != ReleaseStatus.ROLLED_BACK) {
            throw new IllegalStateException("cannot retire from " + bundle.status());
        }
        return put(bundle.withStatus(ReleaseStatus.RETIRED));
    }

    @Override
    public Optional<ReleaseBundle> findById(String bundleId) {
        return Optional.ofNullable(bundles.get(bundleId));
    }

    @Override
    public Optional<ReleaseBundleRef> freezeForRun(String runId, String tenantId, String capabilityCode) {
        if (runId == null || runId.isBlank()) {
            return Optional.empty();
        }
        String frozen = frozenRuns.get(runId);
        if (frozen != null) {
            ReleaseBundle bundle = bundles.get(frozen);
            return bundle == null ? Optional.empty() : Optional.of(bundle.ref());
        }
        if (!allowsNewRun(tenantId, capabilityCode)) {
            return Optional.empty();
        }
        Optional<ReleaseBundle> selected = selectActive(tenantId, capabilityCode);
        if (selected.isEmpty()) {
            return Optional.empty();
        }
        frozenRuns.put(runId, selected.get().ref().bundleId());
        return Optional.of(selected.get().ref());
    }

    @Override
    public boolean allowsNewRun(String tenantId, String capabilityCode) {
        if (selectActive(tenantId, capabilityCode).isPresent()) {
            return true;
        }
        for (ReleaseBundle bundle : bundles.values()) {
            if (eq(capabilityCode, bundle.capabilityCode())
                    && (tenantId == null || tenantId.isBlank() || eq(tenantId, bundle.tenantId()))
                    && bundle.status() == ReleaseStatus.SUSPENDED) {
                return false;
            }
        }
        return true;
    }

    @Override
    public Optional<ReleaseIncident> trip(CapabilityMetrics metrics, CircuitBreakerThresholds thresholds) {
        String metric = circuitBreaker.trippedMetric(metrics, thresholds);
        if (metric == null) {
            return Optional.empty();
        }
        ReleaseIncident last = null;
        for (ReleaseBundle bundle : bundles.values()) {
            if (eq(metrics.capabilityCode(), bundle.capabilityCode())
                    && (bundle.status() == ReleaseStatus.PUBLISHED || bundle.status() == ReleaseStatus.CANARY)) {
                suspend(bundle.ref().bundleId(), metric);
                last = new ReleaseIncident(
                        newId(), bundle.ref().bundleId(), metrics.capabilityCode(), metric, "SUSPENDED", metric);
            }
        }
        return Optional.ofNullable(last);
    }

    @Override
    public List<ReleaseApproval> approvals(String bundleId) {
        return List.copyOf(approvals.getOrDefault(bundleId, List.of()));
    }

    public void restoreBundle(ReleaseBundle bundle) {
        if (bundle != null && bundle.ref() != null && bundle.ref().bundleId() != null) {
            bundles.put(bundle.ref().bundleId(), bundle);
        }
    }

    public void restoreApproval(ReleaseApproval approval) {
        if (approval == null || approval.bundleId() == null) {
            return;
        }
        approvals.computeIfAbsent(approval.bundleId(), ignored -> new CopyOnWriteArrayList<>()).add(approval);
    }

    public void restoreRollout(RolloutRule rule) {
        if (rule != null && rule.bundleId() != null) {
            rollouts.put(rule.bundleId(), rule);
        }
    }

    public void restoreFrozenRun(String runId, String bundleId) {
        if (runId != null && !runId.isBlank() && bundleId != null && !bundleId.isBlank()) {
            frozenRuns.putIfAbsent(runId, bundleId);
        }
    }

    private Optional<ReleaseBundle> selectActive(String tenantId, String capabilityCode) {
        ReleaseBundle published = null;
        ReleaseBundle canary = null;
        for (ReleaseBundle bundle : bundles.values()) {
            if (!eq(capabilityCode, bundle.capabilityCode())) {
                continue;
            }
            if (tenantId != null && !tenantId.isBlank() && !eq(tenantId, bundle.tenantId())) {
                continue;
            }
            if (bundle.status() == ReleaseStatus.PUBLISHED) {
                published = bundle;
            } else if (bundle.status() == ReleaseStatus.CANARY) {
                canary = bundle;
            }
        }
        if (canary != null) {
            RolloutRule rule = rollouts.get(canary.ref().bundleId());
            RolloutSelection selection = rolloutPolicy.select(tenantId, rule);
            if (selection.selected()) {
                return Optional.of(canary);
            }
        }
        return Optional.ofNullable(published);
    }

    private ReleaseBundle require(String bundleId) {
        ReleaseBundle bundle = bundles.get(bundleId);
        if (bundle == null) {
            throw new IllegalArgumentException("unknown bundle: " + bundleId);
        }
        return bundle;
    }

    private static void requireStatus(ReleaseBundle bundle, ReleaseStatus expected) {
        if (bundle.status() != expected) {
            throw new IllegalStateException("expected " + expected + " but was " + bundle.status());
        }
    }

    private ReleaseBundle put(ReleaseBundle bundle) {
        bundles.put(bundle.ref().bundleId(), bundle);
        return bundle;
    }

    private static int distinctApprovers(List<ReleaseApproval> existing) {
        return (int) existing.stream()
                .filter(item -> "APPROVE".equals(item.decision()))
                .map(ReleaseApproval::reviewer)
                .distinct()
                .count();
    }

    private static String bundleHash(CreateBundleCommand command) {
        StringBuilder raw = new StringBuilder(command.capabilityCode());
        Map<String, VersionRef> components = command.components() == null ? Map.of() : command.components();
        for (var entry : components.entrySet()) {
            VersionRef ref = entry.getValue();
            raw.append('|')
                    .append(entry.getKey())
                    .append('=')
                    .append(ref == null ? "" : ref.hash());
        }
        raw.append('|').append(command.evaluationReportHash() == null ? "" : command.evaluationReportHash());
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest).substring(0, 32);
        } catch (Exception ignored) {
            return UUID.randomUUID().toString().replace("-", "").substring(0, 32);
        }
    }

    private static boolean eq(String left, String right) {
        return left == null ? right == null : left.equals(right);
    }

    private static String newId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
