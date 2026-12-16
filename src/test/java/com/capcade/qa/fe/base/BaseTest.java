package com.capcade.qa.fe.base;

import com.capcade.qa.fe.driver.DriverFactory;
import com.capcade.qa.fe.utils.FailureScreenshot;
import java.time.Duration;
import org.openqa.selenium.WebDriver;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

public abstract class BaseTest {
    @BeforeMethod(alwaysRun = true)
    public final void startBrowser() {
        String browser = System.getProperty("browser", "chrome");
        String headless = System.getProperty("headless", "false");
        if (!"true".equalsIgnoreCase(headless) && !"false".equalsIgnoreCase(headless)) {
            throw new IllegalArgumentException("Use -Dheadless=true or -Dheadless=false");
        }

        DriverFactory.start(browser, Boolean.parseBoolean(headless));
        driver().manage()
                .timeouts()
                .implicitlyWait(Duration.ZERO)
                .pageLoadTimeout(Duration.ofSeconds(60))
                .scriptTimeout(Duration.ofSeconds(30));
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
            DriverFactory.quit();
        }
    }
}
