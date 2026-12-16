package com.capcade.qa.be.base;

import com.capcade.qa.common.TestLifecycle;
import com.capcade.qa.config.ApiConfig;

public abstract class BaseApiTest extends TestLifecycle {
    private final ApiConfig config = ApiConfig.fromSystemProperties();

    protected final ApiConfig apiConfig() {
        return config;
    }
}
