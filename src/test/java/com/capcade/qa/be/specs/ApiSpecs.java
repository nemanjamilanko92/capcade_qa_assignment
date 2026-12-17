package com.capcade.qa.be.specs;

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

    public static ResponseSpecification success(ApiSuccess expected) {
        ResponseSpecBuilder builder = new ResponseSpecBuilder().expectStatusCode(expected.status());
        expected.expectations().accept(builder);
        return builder.build();
    }

    public static ResponseSpecification error(ApiError expected) {
        return new ResponseSpecBuilder()
                .expectStatusCode(expected.status())
                .expectContentType(ContentType.JSON)
                .expectBody("code", expected.code())
                .expectBody("message", expected.message())
                .build();
    }
}
