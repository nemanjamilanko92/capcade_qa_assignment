package com.capcade.qa.be.specs;

import static org.hamcrest.Matchers.emptyString;

import com.capcade.qa.config.ApiConfig;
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

    public static RequestSpecification request(ApiConfig config) {
        HttpClientConfig http =
                HttpClientConfig.httpClientConfig()
                        .setParam("http.connection.timeout", config.timeoutMillis())
                        .setParam("http.socket.timeout", config.timeoutMillis());

        return new RequestSpecBuilder()
                .setBaseUri(config.baseUri())
                .setAccept(ContentType.JSON)
                .addFilter(new ApiReportingFilter())
                .setConfig(
                        RestAssuredConfig.config()
                                .httpClient(http)
                                .logConfig(LogConfig.logConfig().blacklistHeader("Authorization")))
                .build();
    }

    public static ResponseSpecification status(int code) {
        return new ResponseSpecBuilder().expectStatusCode(code).build();
    }

    public static ResponseSpecification json(int code) {
        return new ResponseSpecBuilder()
                .expectStatusCode(code)
                .expectContentType(ContentType.JSON)
                .build();
    }

    public static ResponseSpecification noContent() {
        return new ResponseSpecBuilder().expectStatusCode(204).expectBody(emptyString()).build();
    }
}
