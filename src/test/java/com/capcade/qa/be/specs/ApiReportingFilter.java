package com.capcade.qa.be.specs;

import io.qameta.allure.Allure;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

final class ApiReportingFilter implements Filter {
    private static final Logger LOG = LogManager.getLogger();

    @Override
    public Response filter(
            FilterableRequestSpecification request,
            FilterableResponseSpecification responseSpec,
            FilterContext context) {
        String path = request.getUserDefinedPath().split("[?#]", 2)[0];
        String operation = request.getMethod() + " " + path;
        Response response;
        try {
            response = context.next(request, responseSpec);
        } catch (RuntimeException e) {
            LOG.error("{} failed with {}", operation, e.getClass().getSimpleName());
            throw e;
        }
        String summary =
                operation + " -> " + response.statusCode() + " (" + response.time() + " ms)";
        LOG.info("{}", summary);
        if (Allure.getLifecycle().getCurrentTestCaseOrStep().isPresent()) {
            Allure.step(summary);
        }
        return response;
    }
}
