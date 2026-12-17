package com.capcade.qa.fe.driver;

import com.capcade.qa.config.FrameworkConfig;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;

public final class DriverFactory {
    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    private DriverFactory() {}

    public static void start(String browser, boolean headless, Path downloadDirectory) {
        if (DRIVER.get() != null) {
            throw new IllegalStateException("This thread already has an active WebDriver session");
        }

        int width = FrameworkConfig.windowWidth();
        int height = FrameworkConfig.windowHeight();
        String directory = downloadDirectory.toAbsolutePath().toString();
        Map<String, Object> downloadPreferences =
                Map.of(
                        "download.default_directory",
                        directory,
                        "download.prompt_for_download",
                        false);
        WebDriver driver =
                switch (browser.trim().toLowerCase(Locale.ROOT)) {
                    case "chrome" -> {
                        ChromeOptions options = new ChromeOptions();
                        options.setExperimentalOption("prefs", downloadPreferences);
                        options.addArguments("--window-size=" + width + "," + height);
                        if (headless) {
                            options.addArguments("--headless");
                        }
                        yield new ChromeDriver(options);
                    }
                    case "edge" -> {
                        EdgeOptions options = new EdgeOptions();
                        options.setExperimentalOption("prefs", downloadPreferences);
                        options.addArguments("--window-size=" + width + "," + height);
                        if (headless) {
                            options.addArguments("--headless");
                        }
                        yield new EdgeDriver(options);
                    }
                    case "firefox" -> {
                        FirefoxOptions options = new FirefoxOptions();
                        options.addPreference("browser.download.folderList", 2);
                        options.addPreference("browser.download.dir", directory);
                        options.addPreference("browser.download.useDownloadDir", true);
                        options.addPreference(
                                "browser.helperApps.neverAsk.saveToDisk", "image/jpeg");
                        options.addArguments("--width=" + width, "--height=" + height);
                        if (headless) {
                            options.addArguments("-headless");
                        }
                        yield new FirefoxDriver(options);
                    }
                    default ->
                            throw new IllegalArgumentException(
                                    "Unsupported browser '"
                                            + browser
                                            + "'. Use chrome, edge or firefox.");
                };
        DRIVER.set(driver);
    }

    public static WebDriver getDriver() {
        WebDriver driver = DRIVER.get();
        if (driver == null) {
            throw new IllegalStateException("No WebDriver session on this thread");
        }
        return driver;
    }

    public static void quit() {
        WebDriver driver = DRIVER.get();
        try {
            if (driver != null) {
                driver.quit();
            }
        } finally {
            DRIVER.remove();
        }
    }
}
