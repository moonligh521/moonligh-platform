package com.moonligh.consult.framework.runtime.governance;

import java.util.Set;

public record RolloutRule(
        String ruleId,
        String bundleId,
        String capabilityCode,
        Integer percent,
        Set<String> whitelist,
        String status) {

    public RolloutRule {
        whitelist = whitelist == null ? Set.of() : Set.copyOf(whitelist);
    }
}
