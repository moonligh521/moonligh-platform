package com.moonligh.consult.framework.runtime.execution;

import com.moonligh.consult.framework.runtime.contract.ArtifactClassification;

public record ArtifactReceipt(
        String artifactId,
        String artifactType,
        String objectRef,
        String contentHash,
        String schemaVersion,
        String producerRunId,
        ArtifactClassification classification) {}
