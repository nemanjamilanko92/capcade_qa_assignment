package com.capcade.qa.common.utils;

public final class EmailUtils {
    private EmailUtils() {}

    public static String uniqueEmail(String testId) {
        return "qa-" + testId + "@example.com";
    }

    public static String uniqueSubdomainEmail(String testId) {
        return "qa_team-" + testId + "@sub.example.org";
    }
}
