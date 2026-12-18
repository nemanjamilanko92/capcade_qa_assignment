package com.capcade.qa.be.specs;

import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.equalTo;

import com.capcade.qa.config.FrameworkConfig;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.LogConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;

public final class ApiSpecs {
    private ApiSpecs() {}

    public static RequestSpecification request() {
        int timeout = FrameworkConfig.apiTimeoutMillis();
        HttpClientConfig http =
                HttpClientConfig.httpClientConfig()
                        .setParam("http.connection.timeout", timeout)
                        .setParam("http.socket.timeout", timeout);

        return new RequestSpecBuilder()
                .setBaseUri(FrameworkConfig.apiBaseUri())
                .setAccept(ContentType.JSON)
                .addFilter(new ApiReportingFilter())
                .setConfig(
                        RestAssuredConfig.config()
                                .httpClient(http)
                                .logConfig(LogConfig.logConfig().blacklistHeader("Authorization")))
                .build();
    }

    public static ResponseSpecification success(ApiSuccess expected) {
        if (expected == ApiSuccess.NO_CONTENT) {
            return new ResponseSpecBuilder()
                    .expectStatusCode(expected.status)
                    .expectBody(emptyString())
                    .build();
        }
        return json(expected.status);
    }

    public static ResponseSpecification tokenGenerated() {
        return success(ApiSuccess.OK)
                .body("status", equalTo("Success"))
                .body("result", equalTo("User authorized successfully."));
    }

    public static ResponseSpecification authorized() {
        return success(ApiSuccess.OK).body(equalTo("true"));
    }

    public static ResponseSpecification error(ApiError expected) {
        return json(expected.status).body("code", expected.code).body("message", expected.message);
    }

    private static ResponseSpecification json(int status) {
        return new ResponseSpecBuilder()
                .expectStatusCode(status)
                .expectContentType(ContentType.JSON)
                .build();
    }
}
