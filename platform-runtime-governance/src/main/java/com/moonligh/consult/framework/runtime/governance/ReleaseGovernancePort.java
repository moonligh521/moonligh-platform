package com.moonligh.consult.framework.runtime.governance;

import java.util.List;
import java.util.Optional;

public interface ReleaseGovernancePort {

    ReleaseBundle create(CreateBundleCommand command);

    ReleaseBundle submitForReview(String bundleId);

    ReleaseApproval approve(String bundleId, String reviewer, String reportHash, String reason);

    ReleaseBundle reject(String bundleId, String reviewer, String reason);

    ReleaseBundle startCanary(String bundleId, RolloutRule rule);

    ReleaseBundle publish(String bundleId);

    ReleaseBundle suspend(String bundleId, String reason);

    ReleaseBundle rollback(String bundleId);

    ReleaseBundle retire(String bundleId);

    Optional<ReleaseBundle> findById(String bundleId);

    /**
     * 新 Run 解析一次并冻结。SUSPENDED 只拒绝新 Run；已冻结的重试仍返回原 bundle。
     */
    Optional<ReleaseBundleRef> freezeForRun(String runId, String tenantId, String capabilityCode);

    boolean allowsNewRun(String tenantId, String capabilityCode);

    Optional<ReleaseIncident> trip(CapabilityMetrics metrics, CircuitBreakerThresholds thresholds);

    List<ReleaseApproval> approvals(String bundleId);
}
