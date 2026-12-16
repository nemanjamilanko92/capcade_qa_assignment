package com.capcade.qa.common;

import org.testng.ITestResult;
import org.testng.Reporter;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

public abstract class TestLifecycle {
    private final ThreadLocal<TestContext> current = new ThreadLocal<>();

    @BeforeMethod(alwaysRun = true)
    public final void beginTest() {
        current.set(new TestContext());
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
            if (result.getStatus() == ITestResult.FAILURE) {
                Reporter.log(
                        "Failed "
                                + result.getMethod().getQualifiedName()
                                + " ["
                                + context.id()
                                + "]",
                        true);
            }
            context.cleanup().close();
        } catch (AssertionError failure) {
            if (result.getThrowable() != null) {
                result.getThrowable().addSuppressed(failure);
            }
            throw failure;
        } finally {
            current.remove();
        }
    }
}
