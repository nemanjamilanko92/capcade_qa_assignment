package com.capcade.qa.config;

import java.util.List;
import org.testng.IAlterSuiteListener;
import org.testng.xml.XmlSuite;

public final class ParallelSuite implements IAlterSuiteListener {
    @Override
    public void alter(List<XmlSuite> suites) {
        int threads = Integer.parseInt(System.getProperty("test.threads", "2"));
        if (threads < 1) {
            throw new IllegalArgumentException("test.threads must be positive");
        }
        for (XmlSuite suite : suites) {
            suite.setParallel(
                    threads == 1 ? XmlSuite.ParallelMode.NONE : XmlSuite.ParallelMode.METHODS);
            suite.setThreadCount(threads);
            suite.setDataProviderThreadCount(threads);
            suite.shouldUseGlobalThreadPool(true);
        }
    }
}
