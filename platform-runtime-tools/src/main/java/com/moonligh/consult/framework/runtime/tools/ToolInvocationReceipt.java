package com.moonligh.consult.framework.runtime.tools;

import com.moonligh.consult.framework.runtime.contract.ExecutionContext;
import com.moonligh.consult.framework.runtime.contract.ToolDecision;

public record ToolInvocationReceipt(
        String invocationId,
        String runId,
        String toolCode,
        String action,
        ToolDecision decision,
        String rejectCode,
        String requestDigest,
        String responseDigest,
        ToolBudget remaining) {}
