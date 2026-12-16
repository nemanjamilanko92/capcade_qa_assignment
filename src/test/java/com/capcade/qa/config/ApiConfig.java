package com.capcade.qa.config;

import java.net.URI;

public record ApiConfig(URI baseUri, int timeoutMillis) {
    public ApiConfig {
        if (baseUri.getHost() == null
                || !("https".equalsIgnoreCase(baseUri.getScheme())
                        || "http".equalsIgnoreCase(baseUri.getScheme()))
                || baseUri.getUserInfo() != null
                || baseUri.getQuery() != null
                || baseUri.getFragment() != null) {
            throw new IllegalArgumentException(
                    "Expected an HTTP(S) API base URI without credentials, query or fragment");
        }
        if (timeoutMillis <= 0) {
            throw new IllegalArgumentException("api.timeoutMillis must be positive");
        }
    }

    public static ApiConfig fromSystemProperties() {
        return new ApiConfig(
                URI.create(System.getProperty("api.baseUrl", "https://demoqa.com")),
                Integer.parseInt(System.getProperty("api.timeoutMillis", "15000")));
    }
}
