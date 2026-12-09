package com.moonligh.consult.framework.runtime.governance;

/**
 * 开启 {@code require-bundle-for-run} 后，新 Run 未能冻结到 PUBLISHED/CANARY Bundle 时抛出。
 * 与旁路观测失败区分：此异常必须上抛，阻断开跑。
 */
public class ReleaseBundleRequiredException extends IllegalStateException {

    public ReleaseBundleRequiredException(String tenantId, String capabilityCode, String runId) {
        super("RELEASE_BUNDLE_REQUIRED tenant="
                + tenantId
                + " capability="
                + capabilityCode
                + " runId="
                + runId);
    }
}
