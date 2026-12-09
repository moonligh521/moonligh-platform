package com.moonligh.consult.framework.runtime.governance;

/** 按租户白名单或比例选择灰度；结果写入 Run Receipt，不改变领域正文。 */
public final class FeatureRolloutPolicy {

    public RolloutSelection select(String tenantId, RolloutRule rule) {
        if (rule == null || tenantId == null || tenantId.isBlank()) {
            return new RolloutSelection(rule == null ? null : rule.bundleId(), false, "NO_RULE");
        }
        if (rule.whitelist().contains(tenantId)) {
            return new RolloutSelection(rule.bundleId(), true, "WHITELIST");
        }
        int percent = rule.percent() == null ? 0 : Math.max(0, Math.min(100, rule.percent()));
        if (percent <= 0) {
            return new RolloutSelection(rule.bundleId(), false, "PERCENT_ZERO");
        }
        int bucket = Math.floorMod((tenantId + rule.bundleId()).hashCode(), 100);
        boolean selected = bucket < percent;
        return new RolloutSelection(rule.bundleId(), selected, selected ? "PERCENT" : "NOT_SELECTED");
    }
}
