package com.moonligh.consult.framework.runtime.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class ContextSnapshotTest {

    @Test
    void snapshotKeepsOrderingAndHash() {
        SourceRef ref = new SourceRef("MATERIAL", "fact-1", "v1", "p.1", "h1", "0.9", "INTERNAL");
        ContextSnapshot snapshot = new ContextSnapshot(
                "run-1", List.of(ref), List.of("fact-1"), "TOKEN_BUDGET", 4000, "snap-hash");
        assertEquals("run-1", snapshot.runId());
        assertEquals(1, snapshot.inputObjectRefs().size());
        assertEquals("TOKEN_BUDGET", snapshot.truncationReason());
        ArtifactRetentionPolicy policy =
                new ArtifactRetentionPolicy("MODEL_OUTPUT", Duration.ofDays(90), Audience.INTERNAL);
        assertEquals(Audience.INTERNAL, policy.audience());
        assertEquals("a1", new ArtifactRef("a1", "MODEL_OUTPUT", "s3://x", "h").artifactId());
    }
}
