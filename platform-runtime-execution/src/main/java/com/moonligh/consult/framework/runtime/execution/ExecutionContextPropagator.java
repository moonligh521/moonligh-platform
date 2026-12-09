package com.moonligh.consult.framework.runtime.execution;

import com.moonligh.consult.framework.runtime.contract.ExecutionContext;
import java.util.Optional;
import java.util.concurrent.Callable;

public interface ExecutionContextPropagator {

    Runnable wrap(ExecutionContext context, Runnable task);

    <T> Callable<T> wrap(ExecutionContext context, Callable<T> task);

    Optional<ExecutionContext> current();
}
