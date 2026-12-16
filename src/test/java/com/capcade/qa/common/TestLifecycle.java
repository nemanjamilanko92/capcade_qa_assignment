package com.capcade.qa.common;

import java.lang.reflect.Method;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

public abstract class TestLifecycle {
    protected final Logger log = LogManager.getLogger(getClass());
    private final ThreadLocal<TestContext> current = new ThreadLocal<>();

    @BeforeMethod(alwaysRun = true)
    public final void beginTest(Method method) {
        current.set(new TestContext());
        ThreadContext.put("testId", context().id());
        log.info("Starting {}", method.getName());
    }

    protected final TestContext context() {
        TestContext context = current.get();
        if (context == null) {
            throw new IllegalStateException("No active test on this thread");
        }
        return context;
    }

    protected final void onCleanup(Runnable action) {
        context().cleanup().register(action);
    }

    @AfterMethod(alwaysRun = true)
    public final void endTest(ITestResult result) {
        TestContext context = current.get();
        try {
            if (context == null) {
                return;
            }
            context.cleanup().close();
            String name = result.getMethod().getMethodName();
            long duration = result.getEndMillis() - result.getStartMillis();
            switch (result.getStatus()) {
                case ITestResult.SUCCESS -> log.info("Passed {} in {} ms", name, duration);
                case ITestResult.SKIP -> log.warn("Skipped {}", name);
                default -> log.error("Failed {} in {} ms", name, duration);
            }
        } catch (AssertionError failure) {
            log.error(
                    "Cleanup failed for {} ({} errors)",
                    result.getName(),
                    failure.getSuppressed().length);
            if (result.getThrowable() != null) {
                result.getThrowable().addSuppressed(failure);
            }
            throw failure;
        } finally {
            ThreadContext.remove("testId");
            current.remove();
        }
    }
}
