package com.moonligh.consult.framework.runtime.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.moonligh.consult.framework.runtime.contract.AggregateRef;
import com.moonligh.consult.framework.runtime.contract.AggregateTypes;
import com.moonligh.consult.framework.runtime.contract.ExecutionContext;
import com.moonligh.consult.framework.runtime.contract.StageCodeRegistry;
import com.moonligh.consult.framework.runtime.contract.ToolDecision;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InMemoryToolAuthorizationPortTest {

    @BeforeEach
    void registerStage() {
        StageCodeRegistry.clearForTest();
        StageCodeRegistry.register("DRAFT_S4");
    }

    @AfterEach
    void clear() {
        StageCodeRegistry.clearForTest();
    }

    @Test
    void unauthorizedToolIsDeniedBeforeCall() {
        InMemoryToolAuthorizationPort port = new InMemoryToolAuthorizationPort();
        ExecutionContext context = context();
        ToolRequest request = new ToolRequest(
                "pkulaw.search",
                "search",
                "statute",
                1,
                128,
                Map.of("queryHash", "abc"));
        ToolAuthorization authorization = port.authorize(context, request);
        assertEquals(ToolDecision.TOOL_POLICY_VIOLATION, authorization.decision());
        ToolInvocationReceipt receipt = port.record(context, request, authorization);
        assertEquals(ToolDecision.TOOL_POLICY_VIOLATION, receipt.decision());
        assertFalse(receipt.toString().contains("secret-token"));
    }

    @Test
    void allowedToolKeepsOnlyDigestsOnReceipt() {
        InMemoryToolAuthorizationPort port = new InMemoryToolAuthorizationPort();
        port.allow("DRAFT_S4", "pkulaw.search", "search");
        ToolRequest request = new ToolRequest(
                "pkulaw.search",
                "search",
                "statute",
                1,
                128,
                Map.of("queryHash", "abc", "rawQuery", "secret-token"));
        ToolAuthorization authorization = port.authorize(context(), request);
        assertEquals(ToolDecision.ALLOW, authorization.decision());
        ToolInvocationReceipt receipt = port.record(context(), request, authorization);
        assertFalse(receipt.requestDigest().isBlank());
        assertFalse(receipt.toString().contains("secret-token"));
    }

    private static ExecutionContext context() {
        return new ExecutionContext(
                new AggregateRef(AggregateTypes.DRAFT, "task-1", "tenant-a", "owner-1"),
                "run-1",
                "trace-1",
                null,
                "DRAFT_S4",
                "bundle-1",
                null,
                null);
    }
}
