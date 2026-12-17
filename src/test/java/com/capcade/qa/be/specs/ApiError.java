package com.capcade.qa.be.specs;

import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import org.hamcrest.Matcher;

/** Expected HTTP status and JSON fields for DemoQA error responses. */
public record ApiError(int status, Matcher<?> code, Matcher<String> message) {
    public static final ApiError DUPLICATE_ISBN =
            badRequest("1210", "ISBN already present in the User's Collection!");
    public static final ApiError ISBN_NOT_IN_CATALOG =
            badRequest("1205", "ISBN supplied is not available in Books Collection!");
    public static final ApiError ISBN_NOT_IN_COLLECTION =
            badRequest("1206", "ISBN supplied is not available in User's Collection!");
    public static final ApiError UNAUTHORIZED =
            new ApiError(401, notNullValue(), containsStringIgnoringCase("not authorized"));

    private static ApiError badRequest(String code, String message) {
        return new ApiError(400, equalTo(code), equalTo(message));
    }
}
