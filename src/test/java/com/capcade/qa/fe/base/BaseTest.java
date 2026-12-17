package com.capcade.qa.fe.base;

import com.capcade.qa.common.TestLifecycle;
import com.capcade.qa.config.FrameworkConfig;
import com.capcade.qa.fe.driver.DriverFactory;
import java.time.Duration;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

public abstract class BaseTest extends TestLifecycle {
    @BeforeMethod(alwaysRun = true)
    public final void startBrowser() {
        String browser = FrameworkConfig.browser();
        boolean headless = FrameworkConfig.headless();
        log.debug("Starting browser={} headless={}", browser, headless);
        DriverFactory.start(browser, headless);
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
    public final void stopBrowser() {
        log.debug("Closing browser");
        DriverFactory.quit();
    }
}
