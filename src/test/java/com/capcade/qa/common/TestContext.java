package com.capcade.qa.common;

import java.util.UUID;

public final class TestContext {
    private final String id = UUID.randomUUID().toString();
    private final CleanupRegistry cleanup = new CleanupRegistry();

    public String id() {
        return id;
    }

    public CleanupRegistry cleanup() {
        return cleanup;
    }
}
