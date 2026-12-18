package com.capcade.qa.be.specs;

import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import org.hamcrest.Matcher;

/** Expected HTTP status and JSON fields for DemoQA error responses. */
public enum ApiError {
    DUPLICATE_ISBN("1210", "ISBN already present in the User's Collection!"),
    ISBN_NOT_IN_CATALOG("1205", "ISBN supplied is not available in Books Collection!"),
    ISBN_NOT_IN_COLLECTION("1206", "ISBN supplied is not available in User's Collection!"),
    UNAUTHORIZED(401, notNullValue(), containsStringIgnoringCase("not authorized"));

    final int status;
    final Matcher<?> code;
    final Matcher<String> message;

    ApiError(String code, String message) {
        this(400, equalTo(code), equalTo(message));
    }

    ApiError(int status, Matcher<?> code, Matcher<String> message) {
        this.status = status;
        this.code = code;
        this.message = message;
    }
}
