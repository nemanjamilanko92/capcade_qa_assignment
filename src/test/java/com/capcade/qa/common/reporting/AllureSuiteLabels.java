package com.capcade.qa.common.reporting;

import static io.qameta.allure.util.ResultsUtils.FEATURE_LABEL_NAME;
import static io.qameta.allure.util.ResultsUtils.PARENT_SUITE_LABEL_NAME;
import static io.qameta.allure.util.ResultsUtils.SUB_SUITE_LABEL_NAME;
import static io.qameta.allure.util.ResultsUtils.SUITE_LABEL_NAME;
import static io.qameta.allure.util.ResultsUtils.TEST_CLASS_LABEL_NAME;

import com.capcade.qa.config.FrameworkConfig;
import io.qameta.allure.listener.TestLifecycleListener;
import io.qameta.allure.model.Label;
import io.qameta.allure.model.TestResult;
import java.util.Optional;

public final class AllureSuiteLabels implements TestLifecycleListener {
    @Override
    public void beforeTestWrite(TestResult result) {
        String testClass = label(result, TEST_CLASS_LABEL_NAME).orElse("");
        String suite;
        if (testClass.contains(".fe.tests.")) {
            suite = FrameworkConfig.uiSuite();
        } else if (testClass.contains(".be.tests.")) {
            suite = FrameworkConfig.apiSuite();
        } else {
            return;
        }

        // Hide the technical subtitle after TestNG has assigned the history ID.
        result.setFullName("");

        String feature =
                label(result, FEATURE_LABEL_NAME)
                        .orElseGet(() -> testClass.substring(testClass.lastIndexOf('.') + 1));
        for (Label label : result.getLabels()) {
            switch (label.getName()) {
                case PARENT_SUITE_LABEL_NAME -> label.setValue(FrameworkConfig.parentSuite());
                case SUITE_LABEL_NAME -> label.setValue(suite);
                case SUB_SUITE_LABEL_NAME -> label.setValue(feature);
            }
        }
    }

    private static Optional<String> label(TestResult result, String name) {
        return result.getLabels().stream()
                .filter(label -> name.equals(label.getName()))
                .map(Label::getValue)
                .findFirst();
    }
}
