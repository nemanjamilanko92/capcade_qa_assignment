package com.capcade.qa.fe.base;

import com.capcade.qa.common.TestLifecycle;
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
        String browser = System.getProperty("browser", "chrome");
        DriverFactory.start(browser, flag("headless"), flag("bidi"));
        driver().manage()
                .timeouts()
                .implicitlyWait(Duration.ZERO)
                .pageLoadTimeout(Duration.ofSeconds(60))
                .scriptTimeout(Duration.ofSeconds(30));
    }

    private static boolean flag(String name) {
        String value = System.getProperty(name, "false");
        if (!"true".equalsIgnoreCase(value) && !"false".equalsIgnoreCase(value)) {
            throw new IllegalArgumentException("Use -D" + name + "=true or -D" + name + "=false");
        }
        return Boolean.parseBoolean(value);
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
