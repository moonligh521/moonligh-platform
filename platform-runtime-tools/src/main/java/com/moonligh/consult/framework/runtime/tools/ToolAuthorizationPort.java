package com.moonligh.consult.framework.runtime.tools;

import com.moonligh.consult.framework.runtime.contract.ExecutionContext;

public interface ToolAuthorizationPort {

    ToolAuthorization authorize(ExecutionContext context, ToolRequest request);

    ToolInvocationReceipt record(ExecutionContext context, ToolRequest request, ToolAuthorization authorization);
}
