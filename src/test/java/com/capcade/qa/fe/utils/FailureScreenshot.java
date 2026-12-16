package com.capcade.qa.fe.utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.ITestResult;
import org.testng.Reporter;

public final class FailureScreenshot {
    private static final Path DIRECTORY = Path.of("target", "screenshots");

    private FailureScreenshot() {}

    public static void capture(WebDriver driver, ITestResult result) {
        if (!(driver instanceof TakesScreenshot camera)) {
            return;
        }
        try {
            String name = result.getMethod().getMethodName() + "-" + UUID.randomUUID() + ".png";
            Files.createDirectories(DIRECTORY);
            Path file =
                    Files.write(DIRECTORY.resolve(name), camera.getScreenshotAs(OutputType.BYTES));
            Reporter.log("Screenshot: " + file, true);
        } catch (IOException | RuntimeException e) {
            Reporter.log("Could not save screenshot: " + e.getMessage(), true);
        }
    }
}
