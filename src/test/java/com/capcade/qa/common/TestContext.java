package com.capcade.qa.common;

import java.util.UUID;

public record TestContext(String id, CleanupRegistry cleanup) {
    public TestContext() {
        this(UUID.randomUUID().toString(), new CleanupRegistry());
    }
}
