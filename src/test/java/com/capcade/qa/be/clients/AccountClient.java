package com.capcade.qa.be.clients;

import com.capcade.qa.be.base.BaseApi;
import com.capcade.qa.be.models.Credentials;
import com.capcade.qa.config.ApiConfig;
import io.restassured.response.Response;

public final class AccountClient extends BaseApi {
    private static final String ACCOUNT = "/Account/v1";
    private static final String USERS = ACCOUNT + "/User";
    private static final String USER = USERS + "/{userId}";

    public AccountClient(ApiConfig config) {
        super(config);
    }

    public AccountClient(ApiConfig config, String token) {
        super(config, token);
    }

    public Response createUser(Credentials credentials) {
        return post(USERS, credentials);
    }

    public Response generateToken(Credentials credentials) {
        return post(ACCOUNT + "/GenerateToken", credentials);
    }

    public Response authorized(Credentials credentials) {
        return post(ACCOUNT + "/Authorized", credentials);
    }

    public Response getUser(String userId) {
        return get(USER, userId);
    }

    public Response deleteUser(String userId) {
        return delete(USER, userId);
    }
}
