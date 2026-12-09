package com.moonligh.consult.framework.runtime.governance;

import java.util.Map;

public record CreateBundleCommand(
        String tenantId,
        String capabilityCode,
        String version,
        Map<String, VersionRef> components,
        String evaluationReportRef,
        String evaluationReportHash) {}
