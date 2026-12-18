package com.capcade.qa.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;

public final class FrameworkConfig {
    private static final String RESOURCE = "/framework.properties";
    private static final Properties DEFAULTS = loadDefaults();

    private FrameworkConfig() {}

    private static Properties loadDefaults() {
        Properties defaults = new Properties();
        try (InputStream stream = FrameworkConfig.class.getResourceAsStream(RESOURCE)) {
            if (stream == null) {
                throw new IllegalStateException("Missing classpath resource " + RESOURCE);
            }
            defaults.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
            return defaults;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + RESOURCE, e);
        }
    }

    private static String value(String key) {
        String value = System.getProperty(key, DEFAULTS.getProperty(key));
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing or blank setting: " + key);
        }
        return value.strip();
    }

    private static int positiveInt(String key) {
        int number;
        try {
            number = Integer.parseInt(value(key));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(key + " must be an integer", e);
        }
        if (number <= 0) {
            throw new IllegalArgumentException(key + " must be positive");
        }
        return number;
    }

    private static boolean flag(String key) {
        String setting = value(key);
        if (!"true".equalsIgnoreCase(setting) && !"false".equalsIgnoreCase(setting)) {
            throw new IllegalArgumentException(key + " must be true or false");
        }
        return Boolean.parseBoolean(setting);
    }

    public static URI apiBaseUri() {
        URI uri = URI.create(value("api.baseUrl"));
        if (uri.getHost() == null
                || !("https".equalsIgnoreCase(uri.getScheme())
                        || "http".equalsIgnoreCase(uri.getScheme()))
                || uri.getUserInfo() != null
                || uri.getQuery() != null
                || uri.getFragment() != null) {
            throw new IllegalArgumentException(
                    "Expected an HTTP(S) API base URI without credentials, query or fragment");
        }
        return uri;
    }

    public static int apiTimeoutMillis() {
        return positiveInt("api.timeoutMillis");
    }

    public static int threads() {
        return positiveInt("test.threads");
    }

    public static URI uiBaseUri() {
        return URI.create(value("ui.baseUrl"));
    }

    public static String browser() {
        return value("browser");
    }

    public static boolean headless() {
        return flag("headless");
    }

    public static boolean autoOpenReport() {
        return flag("allure.autoOpen") && !headless() && System.getenv("CI") == null;
    }

    public static String parentSuite() {
        return value("allure.parentSuite");
    }

    public static String uiSuite() {
        return value("allure.uiSuite");
    }

    public static String apiSuite() {
        return value("allure.apiSuite");
    }

    public static int windowWidth() {
        return positiveInt("ui.windowWidth");
    }

    public static int windowHeight() {
        return positiveInt("ui.windowHeight");
    }

    public static Duration explicitWait() {
        return Duration.ofSeconds(positiveInt("ui.waitSeconds"));
    }

    public static Duration pageLoadTimeout() {
        return Duration.ofSeconds(positiveInt("ui.pageLoadSeconds"));
    }

    public static Duration scriptTimeout() {
        return Duration.ofSeconds(positiveInt("ui.scriptSeconds"));
    }

    public static Path screenshotDirectory() {
        return Path.of(value("ui.screenshotDir"));
    }

    public static Path downloadDirectory() {
        return Path.of(value("ui.downloadDir"));
    }
}
