package com.capcade.qa.be.specs;

public enum ApiSuccess {
    OK(200),
    CREATED(201),
    NO_CONTENT(204);

    final int status;

    ApiSuccess(int status) {
        this.status = status;
    }
}
