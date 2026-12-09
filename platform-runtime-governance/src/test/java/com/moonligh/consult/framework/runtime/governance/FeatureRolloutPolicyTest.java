package com.moonligh.consult.framework.runtime.governance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class FeatureRolloutPolicyTest {

    private final FeatureRolloutPolicy policy = new FeatureRolloutPolicy();

    @Test
    void whitelistWinsOverZeroPercent() {
        RolloutRule rule = new RolloutRule("r1", "bundle-1", "CASE_ANALYSIS", 0, Set.of("tenant-a"), "ACTIVE");
        assertTrue(policy.select("tenant-a", rule).selected());
        assertEquals("WHITELIST", policy.select("tenant-a", rule).reason());
        assertFalse(policy.select("tenant-b", rule).selected());
    }

    @Test
    void percentUsesStableTenantBundleBucket() {
        RolloutRule all = new RolloutRule("r1", "bundle-1", "CASE_ANALYSIS", 100, Set.of(), "ACTIVE");
        assertTrue(policy.select("tenant-z", all).selected());
        RolloutRule none = new RolloutRule("r1", "bundle-1", "CASE_ANALYSIS", 0, Set.of(), "ACTIVE");
        assertFalse(policy.select("tenant-z", none).selected());
    }
}
