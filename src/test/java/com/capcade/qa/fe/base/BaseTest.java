package com.capcade.qa.fe.base;

import com.capcade.qa.common.TestLifecycle;
import com.capcade.qa.config.FrameworkConfig;
import com.capcade.qa.fe.driver.DriverFactory;
import com.capcade.qa.fe.utils.FailureScreenshot;
import java.time.Duration;
import org.openqa.selenium.WebDriver;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

public abstract class BaseTest extends TestLifecycle {
    @BeforeMethod(alwaysRun = true)
    public final void startBrowser() {
        log.debug(
                "Starting browser={} headless={} bidi={}",
                FrameworkConfig.browser(),
                FrameworkConfig.headless(),
                FrameworkConfig.bidi());
        DriverFactory.start(FrameworkConfig.browser(), FrameworkConfig.headless());
        driver().manage()
                .timeouts()
                .implicitlyWait(Duration.ZERO)
                .pageLoadTimeout(FrameworkConfig.pageLoadTimeout())
                .scriptTimeout(FrameworkConfig.scriptTimeout());
    }

    protected final WebDriver driver() {
        return DriverFactory.getDriver();
    }

    @AfterMethod(alwaysRun = true)
    public final void stopBrowser(ITestResult result) {
        try {
            if (result.getStatus() == ITestResult.FAILURE) {
                FailureScreenshot.capture(driver(), result);
            }
        } finally {
            log.debug("Closing browser");
            DriverFactory.quit();
        }
    }
}
