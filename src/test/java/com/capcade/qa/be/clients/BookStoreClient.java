package com.capcade.qa.be.clients;

import com.capcade.qa.be.base.BaseApi;
import com.capcade.qa.config.ApiConfig;
import io.restassured.response.Response;
import java.util.List;

public final class BookStoreClient extends BaseApi {
    private static final String BOOK = "/BookStore/v1/Book";
    private static final String BOOKS = "/BookStore/v1/Books";

    public BookStoreClient(ApiConfig config) {
        super(config);
    }

    public BookStoreClient(ApiConfig config, String token) {
        super(config, token);
    }

    public Response getBooks() {
        return get(BOOKS);
    }

    public Response addBook(String userId, String isbn) {
        return post(BOOKS, new AddBooks(userId, List.of(new Isbn(isbn))));
    }

    public Response replaceBook(String userId, String currentIsbn, String newIsbn) {
        return put(BOOKS + "/{isbn}", new UserBook(userId, newIsbn), currentIsbn);
    }

    public Response removeBook(String userId, String isbn) {
        return deleteWithBody(BOOK, new UserBook(userId, isbn));
    }

    private record Isbn(String isbn) {}

    private record AddBooks(String userId, List<Isbn> collectionOfIsbns) {}

    private record UserBook(String userId, String isbn) {}
}
