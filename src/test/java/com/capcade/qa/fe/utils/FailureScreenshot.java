package com.capcade.qa.fe.utils;

import com.capcade.qa.config.FrameworkConfig;
import com.capcade.qa.fe.base.BaseTest;
import com.capcade.qa.fe.driver.DriverFactory;
import io.qameta.allure.Allure;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.IInvokedMethod;
import org.testng.IInvokedMethodListener;
import org.testng.ITestResult;

public final class FailureScreenshot implements IInvokedMethodListener {
    private static final Logger LOG = LogManager.getLogger();

    // The test is still active in Allure here. @AfterMethod has its own fixture
    // context.
    @Override
    public void afterInvocation(IInvokedMethod method, ITestResult result) {
        if (!method.isTestMethod()
                || !(result.getInstance() instanceof BaseTest)
                || result.getStatus() != ITestResult.FAILURE) {
            return;
        }
        byte[] png;
        try {
            WebDriver driver = DriverFactory.getDriver();
            if (!(driver instanceof TakesScreenshot camera)) {
                return;
            }
            png = camera.getScreenshotAs(OutputType.BYTES);
        } catch (RuntimeException e) {
            LOG.warn("Could not capture screenshot", e);
            return;
        }
        try {
            Allure.addAttachment(
                    "Failure screenshot", "image/png", new ByteArrayInputStream(png), ".png");
        } catch (RuntimeException e) {
            LOG.warn("Could not attach screenshot to Allure", e);
        }
        try {
            String name = result.getMethod().getMethodName() + "-" + UUID.randomUUID() + ".png";
            Path directory = Files.createDirectories(FrameworkConfig.screenshotDirectory());
            Path file = Files.write(directory.resolve(name), png);
            LOG.info("Saved screenshot {}", file);
        } catch (IOException | RuntimeException e) {
            LOG.warn("Could not save screenshot", e);
        }
    }
}
