package com.moonligh.consult.framework.runtime.execution;

import com.moonligh.consult.framework.runtime.contract.ExecutionContext;
import com.moonligh.consult.framework.runtime.contract.RunStatus;
import java.util.List;

public record ExecutionRunView(
        ExecutionContext context, RunStatus status, int attemptNo, List<SpanHandle> spans) {}
