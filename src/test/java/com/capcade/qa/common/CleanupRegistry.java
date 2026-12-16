package com.capcade.qa.common;

import java.util.ArrayDeque;
import java.util.Deque;

public final class CleanupRegistry implements AutoCloseable {
    private final Deque<Runnable> actions = new ArrayDeque<>();
    private boolean closed;

    public void register(Runnable action) {
        if (closed) {
            throw new IllegalStateException("Cleanup has already started");
        }
        actions.push(action);
    }

    @Override
    public void close() {
        closed = true;
        AssertionError failures = null;
        while (!actions.isEmpty()) {
            try {
                actions.pop().run();
            } catch (RuntimeException | AssertionError failure) {
                if (failures == null) {
                    failures = new AssertionError("Test resource cleanup failed");
                }
                failures.addSuppressed(failure);
            }
        }
        if (failures != null) {
            throw failures;
        }
    }
}
