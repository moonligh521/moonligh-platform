package com.moonligh.consult.framework.runtime.execution;

public record PromptManifestReceipt(
        String manifestHash,
        String releaseBundleId,
        String componentVersionsJson,
        String schemaHash,
        String toolPolicyHash) {}
