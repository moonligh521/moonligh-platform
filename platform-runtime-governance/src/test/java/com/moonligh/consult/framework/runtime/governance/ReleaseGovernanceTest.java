package com.moonligh.consult.framework.runtime.governance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ReleaseGovernanceTest {

    @Test
    void twoDistinctApproversAndMatchingHashReachApproved() {
        InMemoryReleaseGovernance gov = new InMemoryReleaseGovernance();
        ReleaseBundle created = draft(gov, "tenant-a", "CASE_ANALYSIS", "eval-hash");
        gov.submitForReview(created.ref().bundleId());
        gov.approve(created.ref().bundleId(), "alice", "eval-hash", "ok");
        assertEquals(ReleaseStatus.REVIEWING, gov.findById(created.ref().bundleId()).orElseThrow().status());
        gov.approve(created.ref().bundleId(), "bob", "eval-hash", "ok");
        assertEquals(ReleaseStatus.APPROVED, gov.findById(created.ref().bundleId()).orElseThrow().status());
    }

    @Test
    void sameAccountCannotProvideBothApprovals() {
        InMemoryReleaseGovernance gov = new InMemoryReleaseGovernance();
        ReleaseBundle created = draft(gov, "tenant-a", "CASE_ANALYSIS", "eval-hash");
        gov.submitForReview(created.ref().bundleId());
        gov.approve(created.ref().bundleId(), "alice", "eval-hash", "ok");
        assertThrows(
                IllegalArgumentException.class,
                () -> gov.approve(created.ref().bundleId(), "alice", "eval-hash", "again"));
        assertEquals(ReleaseStatus.REVIEWING, gov.findById(created.ref().bundleId()).orElseThrow().status());
    }

    @Test
    void evaluationReportHashMustMatchBundle() {
        InMemoryReleaseGovernance gov = new InMemoryReleaseGovernance();
        ReleaseBundle created = draft(gov, "tenant-a", "CASE_ANALYSIS", "eval-hash");
        gov.submitForReview(created.ref().bundleId());
        assertThrows(
                IllegalArgumentException.class,
                () -> gov.approve(created.ref().bundleId(), "alice", "other-hash", "mismatch"));
    }

    @Test
    void freezeReusesBundleAfterSuspendAndDoesNotBlockNewBusinessWithoutBundle() {
        InMemoryReleaseGovernance gov = new InMemoryReleaseGovernance();
        ReleaseBundle published = publish(gov, "tenant-a", "CASE_ANALYSIS");
        String frozen = gov.freezeForRun("run-1", "tenant-a", "CASE_ANALYSIS").orElseThrow().bundleId();
        assertEquals(published.ref().bundleId(), frozen);

        gov.suspend(published.ref().bundleId(), "incident");
        assertEquals(
                published.ref().bundleId(),
                gov.freezeForRun("run-1", "tenant-a", "CASE_ANALYSIS").orElseThrow().bundleId());
        assertTrue(gov.freezeForRun("run-2", "tenant-a", "CASE_ANALYSIS").isEmpty());
        assertFalse(gov.allowsNewRun("tenant-a", "CASE_ANALYSIS"));
        assertTrue(gov.allowsNewRun("tenant-a", "DRAFT"));
    }

    @Test
    void missingPublishedBundleDoesNotBlockCurrentTraffic() {
        InMemoryReleaseGovernance gov = new InMemoryReleaseGovernance();
        assertTrue(gov.allowsNewRun("tenant-a", "CASE_ANALYSIS"));
        assertTrue(gov.freezeForRun("run-1", "tenant-a", "CASE_ANALYSIS").isEmpty());
    }

    @Test
    void canaryWhitelistSelectsCanaryOtherwiseFallsBackToPublished() {
        InMemoryReleaseGovernance gov = new InMemoryReleaseGovernance();
        ReleaseBundle published = publish(gov, "tenant-a", "CASE_ANALYSIS");
        ReleaseBundle canary = approve(gov, "tenant-a", "CASE_ANALYSIS", "canary-hash");
        gov.startCanary(
                canary.ref().bundleId(),
                new RolloutRule("rule-1", canary.ref().bundleId(), "CASE_ANALYSIS", 0, Set.of("tenant-a"), "ACTIVE"));
        assertEquals(
                canary.ref().bundleId(),
                gov.freezeForRun("run-canary", "tenant-a", "CASE_ANALYSIS").orElseThrow().bundleId());
        assertNotEquals(published.ref().bundleId(), canary.ref().bundleId());
    }

    @Test
    void circuitBreakerTripsByCapabilityNotModelName() {
        InMemoryReleaseGovernance gov = new InMemoryReleaseGovernance();
        ReleaseBundle published = publish(gov, "tenant-a", "CASE_ANALYSIS");
        gov.freezeForRun("run-live", "tenant-a", "CASE_ANALYSIS");
        CircuitBreakerThresholds thresholds = new CircuitBreakerThresholds("CASE_ANALYSIS", 0.01, 0.2, 0.2, 0.2);
        assertTrue(gov.trip(new CapabilityMetrics("CASE_ANALYSIS", 0.0, 0.0, 0.0, 0.0), thresholds).isEmpty());
        assertEquals(
                "FATAL_LEAK",
                gov.trip(new CapabilityMetrics("CASE_ANALYSIS", 0.5, 0.0, 0.0, 0.0), thresholds)
                        .orElseThrow()
                        .metricCode());
        assertEquals(ReleaseStatus.SUSPENDED, gov.findById(published.ref().bundleId()).orElseThrow().status());
        assertEquals(
                published.ref().bundleId(),
                gov.freezeForRun("run-live", "tenant-a", "CASE_ANALYSIS").orElseThrow().bundleId());
        assertTrue(gov.freezeForRun("run-new", "tenant-a", "CASE_ANALYSIS").isEmpty());
    }

    @Test
    void illegalTransitionsAreRejected() {
        InMemoryReleaseGovernance gov = new InMemoryReleaseGovernance();
        ReleaseBundle created = draft(gov, "tenant-a", "CASE_ANALYSIS", "eval-hash");
        assertThrows(IllegalStateException.class, () -> gov.publish(created.ref().bundleId()));
        gov.submitForReview(created.ref().bundleId());
        gov.reject(created.ref().bundleId(), "alice", "no");
        assertEquals(ReleaseStatus.REJECTED, gov.findById(created.ref().bundleId()).orElseThrow().status());
        assertThrows(IllegalStateException.class, () -> gov.suspend(created.ref().bundleId(), "late"));
    }

    private static ReleaseBundle publish(InMemoryReleaseGovernance gov, String tenant, String capability) {
        ReleaseBundle approved = approve(gov, tenant, capability, "eval-hash");
        return gov.publish(approved.ref().bundleId());
    }

    private static ReleaseBundle approve(InMemoryReleaseGovernance gov, String tenant, String capability, String hash) {
        ReleaseBundle created = draft(gov, tenant, capability, hash);
        gov.submitForReview(created.ref().bundleId());
        gov.approve(created.ref().bundleId(), "alice", hash, "ok");
        gov.approve(created.ref().bundleId(), "bob", hash, "ok");
        return gov.findById(created.ref().bundleId()).orElseThrow();
    }

    private static ReleaseBundle draft(InMemoryReleaseGovernance gov, String tenant, String capability, String hash) {
        return gov.create(new CreateBundleCommand(
                tenant,
                capability,
                "v1",
                Map.of("prompt", new VersionRef("prompt", "p1", "phash")),
                "eval://report",
                hash));
    }
}
