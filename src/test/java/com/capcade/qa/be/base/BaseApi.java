package com.capcade.qa.be.base;

import com.capcade.qa.be.specs.ApiSpecs;
import com.capcade.qa.config.ApiConfig;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.util.Objects;

public abstract class BaseApi {
    private final ApiConfig config;
    private final String bearerToken;

    protected BaseApi() {
        this(ApiConfig.fromSystemProperties());
    }

    protected BaseApi(ApiConfig config) {
        this.config = Objects.requireNonNull(config);
        this.bearerToken = null;
    }

    protected BaseApi(ApiConfig config, String bearerToken) {
        this.config = Objects.requireNonNull(config);
        if (bearerToken == null || bearerToken.isBlank()) {
            throw new IllegalArgumentException("Bearer token must not be blank");
        }
        this.bearerToken = bearerToken;
    }

    // REST Assured specifications are mutable. Never reuse one across requests.
    protected final RequestSpecification request() {
        RequestSpecification request = RestAssured.given().spec(ApiSpecs.request(config));
        if (bearerToken != null) {
            request.auth().oauth2(bearerToken);
        }
        return request;
    }

    protected final Response get(String path, Object... pathParams) {
        return request().get(path, pathParams);
    }

    protected final Response post(String path, Object body, Object... pathParams) {
        return jsonRequest(body).post(path, pathParams);
    }

    protected final Response put(String path, Object body, Object... pathParams) {
        return jsonRequest(body).put(path, pathParams);
    }

    protected final Response delete(String path, Object... pathParams) {
        return request().delete(path, pathParams);
    }

    protected final Response deleteWithBody(String path, Object body, Object... pathParams) {
        return jsonRequest(body).delete(path, pathParams);
    }

    private RequestSpecification jsonRequest(Object body) {
        return request().contentType(ContentType.JSON).body(body);
    }
}
