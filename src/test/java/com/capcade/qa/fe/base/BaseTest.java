package com.capcade.qa.fe.base;

import com.capcade.qa.common.TestLifecycle;
import com.capcade.qa.config.FrameworkConfig;
import com.capcade.qa.fe.driver.DriverFactory;
import com.capcade.qa.fe.pages.PageObjectManager;
import com.capcade.qa.fe.utils.DownloadDirectory;
import com.capcade.qa.fe.utils.FailureScreenshot;
import java.io.IOException;
import java.time.Duration;
import org.openqa.selenium.WebDriver;
import org.testng.IConfigurable;
import org.testng.IConfigureCallBack;
import org.testng.ITestResult;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

public abstract class BaseTest extends TestLifecycle implements IConfigurable {
    private record UiSession(PageObjectManager pages, DownloadDirectory downloads) {}

    private final ThreadLocal<UiSession> currentSession = new ThreadLocal<>();

    @Override
    public final void run(IConfigureCallBack callback, ITestResult result) {
        callback.runConfigurationMethod(result);
        // TestNG exposes the failure here while Allure still has the fixture open.
        Throwable failure = result.getThrowable();
        if (failure != null
                && (result.getMethod().isBeforeMethodConfiguration()
                        || (result.getMethod().isAfterMethodConfiguration()
                                && currentSession.get() != null))
                && !(failure instanceof SkipException)
                && !(failure.getCause() instanceof SkipException)) {
            FailureScreenshot.capture(result.getMethod().getMethodName());
        }
    }

    @BeforeMethod(alwaysRun = true)
    public final void startBrowser() throws IOException {
        String browser = FrameworkConfig.browser();
        boolean headless = FrameworkConfig.headless();
        log.debug("Starting browser={} headless={}", browser, headless);
        DownloadDirectory downloads = new DownloadDirectory(FrameworkConfig.downloadDirectory());
        onCleanup(downloads::close);
        DriverFactory.start(browser, headless, downloads.path());
        WebDriver driver = DriverFactory.getDriver();
        driver.manage()
                .timeouts()
                .implicitlyWait(Duration.ZERO)
                .pageLoadTimeout(FrameworkConfig.pageLoadTimeout())
                .scriptTimeout(FrameworkConfig.scriptTimeout());
        currentSession.set(new UiSession(new PageObjectManager(driver), downloads));
    }

    private UiSession session() {
        UiSession session = currentSession.get();
        if (session == null) {
            throw new IllegalStateException("No active UI test on this thread");
        }
        return session;
    }

    protected final PageObjectManager pages() {
        return session().pages();
    }

    protected final DownloadDirectory downloads() {
        return session().downloads();
    }

    @AfterMethod(alwaysRun = true)
    public final void stopBrowser() {
        currentSession.remove();
        log.debug("Closing browser");
        DriverFactory.quit();
    }
}
