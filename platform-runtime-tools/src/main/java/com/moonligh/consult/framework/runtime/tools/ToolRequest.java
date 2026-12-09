package com.moonligh.consult.framework.runtime.tools;

import java.util.Map;

public record ToolRequest(
        String toolCode,
        String action,
        String dataDomain,
        int requestedCalls,
        long requestedBytes,
        Map<String, String> safeTags) {}
