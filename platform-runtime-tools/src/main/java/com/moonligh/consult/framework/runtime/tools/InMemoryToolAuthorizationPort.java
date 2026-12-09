package com.moonligh.consult.framework.runtime.tools;

import com.moonligh.consult.framework.runtime.contract.ExecutionContext;
import com.moonligh.consult.framework.runtime.contract.ToolDecision;
import com.moonligh.consult.framework.runtime.execution.PayloadDigest;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;

/**
 * 按 stageCode + toolCode + action 授权。未注册工具在调用前返回 TOOL_POLICY_VIOLATION。
 */
public final class InMemoryToolAuthorizationPort implements ToolAuthorizationPort {

    private final Set<String> allowed = ConcurrentHashMap.newKeySet();
    private final List<ToolInvocationReceipt> receipts = new CopyOnWriteArrayList<>();
    private final ToolBudget defaultBudget = new ToolBudget(8, 1_000_000L, 60_000L);

    public void allow(String stageCode, String toolCode, String action) {
        allowed.add(permissionKey(stageCode, toolCode, action));
    }

    @Override
    public ToolAuthorization authorize(ExecutionContext context, ToolRequest request) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(request, "request");
        if (request.requestedCalls() > defaultBudget.remainingCalls()
                || request.requestedBytes() > defaultBudget.remainingBytes()) {
            return new ToolAuthorization(
                    ToolDecision.TOOL_POLICY_VIOLATION, "TOOL_BUDGET_EXCEEDED", defaultBudget, Map.of());
        }
        if (allowed.contains(permissionKey(context.stageCode(), request.toolCode(), request.action()))) {
            return new ToolAuthorization(ToolDecision.ALLOW, null, defaultBudget, Map.of());
        }
        return new ToolAuthorization(ToolDecision.TOOL_POLICY_VIOLATION, "TOOL_POLICY_VIOLATION", defaultBudget, Map.of());
    }

    @Override
    public ToolInvocationReceipt record(
            ExecutionContext context, ToolRequest request, ToolAuthorization authorization) {
        String digest = PayloadDigest.sha256(
                request.toolCode(), request.action(), request.dataDomain(), String.valueOf(request.safeTags()));
        ToolInvocationReceipt receipt = new ToolInvocationReceipt(
                UUID.randomUUID().toString().replace("-", ""),
                context.runId(),
                request.toolCode(),
                request.action(),
                authorization.decision(),
                authorization.rejectCode(),
                digest,
                null,
                authorization.remaining());
        receipts.add(receipt);
        return receipt;
    }

    public List<ToolInvocationReceipt> receipts() {
        return List.copyOf(receipts);
    }

    private static String permissionKey(String stageCode, String toolCode, String action) {
        return String.valueOf(stageCode) + '\0' + toolCode + '\0' + action;
    }
}
