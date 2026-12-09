package com.moonligh.consult.framework.runtime.governance;

public record ReleaseApproval(
        String approvalId,
        String bundleId,
        String decision,
        String reviewer,
        String reason,
        String reportHash) {}
