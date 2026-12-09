package com.moonligh.consult.framework.runtime.execution;

import com.moonligh.consult.framework.runtime.contract.ExecutionContext;
import java.util.Optional;
import java.util.concurrent.Callable;

public final class ThreadLocalExecutionContextPropagator implements ExecutionContextPropagator {

    private static final ThreadLocal<ExecutionContext> HOLDER = new ThreadLocal<>();

    @Override
    public Runnable wrap(ExecutionContext context, Runnable task) {
        return () -> {
            ExecutionContext previous = HOLDER.get();
            HOLDER.set(context);
            try {
                task.run();
            } finally {
                restore(previous);
            }
        };
    }

    @Override
    public <T> Callable<T> wrap(ExecutionContext context, Callable<T> task) {
        return () -> {
            ExecutionContext previous = HOLDER.get();
            HOLDER.set(context);
            try {
                return task.call();
            } finally {
                restore(previous);
            }
        };
    }

    @Override
    public Optional<ExecutionContext> current() {
        return Optional.ofNullable(HOLDER.get());
    }

    public void bind(ExecutionContext context) {
        if (context == null) {
            HOLDER.remove();
        } else {
            HOLDER.set(context);
        }
    }

    private static void restore(ExecutionContext previous) {
        if (previous == null) {
            HOLDER.remove();
        } else {
            HOLDER.set(previous);
        }
    }
}
