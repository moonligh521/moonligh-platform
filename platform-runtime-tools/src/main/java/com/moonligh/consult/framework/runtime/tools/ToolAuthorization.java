package com.moonligh.consult.framework.runtime.tools;

import com.moonligh.consult.framework.runtime.contract.ToolDecision;
import java.util.Map;

public record ToolAuthorization(
        ToolDecision decision, String rejectCode, ToolBudget remaining, Map<String, String> clippedScope) {}
