package com.moonligh.consult.framework.runtime.governance;

import java.time.Instant;
import java.util.Map;

public record ReleaseBundle(
        ReleaseBundleRef ref,
        String tenantId,
        String capabilityCode,
        Map<String, VersionRef> components,
        String evaluationReportRef,
        String evaluationReportHash,
        ReleaseStatus status,
        Instant effectiveAt) {

    public ReleaseBundle {
        if (ref == null) {
            throw new IllegalArgumentException("ref is required");
        }
        if (capabilityCode == null || capabilityCode.isBlank()) {
            throw new IllegalArgumentException("capabilityCode is required");
        }
        components = components == null ? Map.of() : Map.copyOf(components);
        if (status == null) {
            status = ReleaseStatus.DRAFT;
        }
    }

    public ReleaseBundle withStatus(ReleaseStatus next) {
        return new ReleaseBundle(
                ref, tenantId, capabilityCode, components, evaluationReportRef, evaluationReportHash, next, effectiveAt);
    }
}
