package com.capcade.qa.be.specs;

import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.equalTo;

import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.http.ContentType;
import java.util.function.Consumer;

/** Expected HTTP status and response checks shared by successful DemoQA requests. */
public record ApiSuccess(int status, Consumer<ResponseSpecBuilder> expectations) {
    private static final Consumer<ResponseSpecBuilder> JSON =
            spec -> spec.expectContentType(ContentType.JSON);

    public static final ApiSuccess OK = new ApiSuccess(200, JSON);
    public static final ApiSuccess CREATED = new ApiSuccess(201, JSON);
    public static final ApiSuccess NO_CONTENT =
            new ApiSuccess(204, spec -> spec.expectBody(emptyString()));
    public static final ApiSuccess TOKEN_GENERATED =
            OK.with(
                    spec ->
                            spec.expectBody("status", equalTo("Success"))
                                    .expectBody(
                                            "result", equalTo("User authorized successfully.")));
    public static final ApiSuccess AUTHORIZED = OK.with(spec -> spec.expectBody(equalTo("true")));

    private ApiSuccess with(Consumer<ResponseSpecBuilder> checks) {
        return new ApiSuccess(status, expectations.andThen(checks));
    }
}
