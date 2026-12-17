package com.capcade.qa.be.tests;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

import com.capcade.qa.be.base.BaseApiTest;
import com.capcade.qa.be.clients.AccountClient;
import com.capcade.qa.be.clients.BookStoreClient;
import com.capcade.qa.be.models.Book;
import com.capcade.qa.be.models.Credentials;
import com.capcade.qa.be.models.User;
import com.capcade.qa.be.specs.ApiSpecs;
import com.capcade.qa.data.BookStoreData;
import io.qameta.allure.Allure;
import io.qameta.allure.Feature;
import io.restassured.response.Response;
import java.time.Instant;
import java.util.List;
import org.testng.annotations.Test;

@Feature("Book Store")
public class BookStoreTest extends BaseApiTest {
    private record Session(
            String userId, String username, AccountClient account, BookStoreClient store) {}

    @Test(description = "Add, replace and remove a book from a new user's collection")
    public void shouldManageBookCollection() {
        Session session = registerAndAuthenticate();
        List<Book> catalog = getCatalog(session);
        Book first = catalog.get(0);
        Book second = catalog.get(1);

        addBook(session, first);
        assertCollection(session, first);

        Allure.step(
                "Replace the original book and check the returned collection",
                () -> {
                    Response response =
                            session.store()
                                    .replaceBook(session.userId(), first.isbn(), second.isbn());
                    response.then().spec(ApiSpecs.json(200));
                    assertUser(session, response.as(User.class), List.of(second));
                });
        assertCollection(session, second);

        Allure.step(
                "Remove the replacement book",
                () -> {
                    session.store()
                            .removeBook(session.userId(), second.isbn())
                            .then()
                            .spec(ApiSpecs.noContent());
                });
        assertCollection(session);
    }

    @Test(description = "Reject a duplicate ISBN and keep exactly one copy")
    public void shouldRejectDuplicateBook() {
        Session session = registerAndAuthenticate();
        Book book = getCatalog(session).get(0);
        addBook(session, book);

        Response duplicate = session.store().addBook(session.userId(), book.isbn());
        assertApiError(duplicate, "1210", "ISBN already present in the User's Collection!");
        assertCollection(session, book);
    }

    @Test(description = "Reject an unknown replacement ISBN and preserve the original book")
    public void shouldRejectUnknownReplacement() {
        Session session = registerAndAuthenticate();
        List<Book> catalog = getCatalog(session);
        assertFalse(
                catalog.stream().anyMatch(book -> book.isbn().equals(BookStoreData.UNKNOWN_ISBN)),
                "The negative test ISBN exists in the catalog");
        Book original = catalog.get(0);
        addBook(session, original);

        Response replacement =
                session.store()
                        .replaceBook(session.userId(), original.isbn(), BookStoreData.UNKNOWN_ISBN);
        assertApiError(replacement, "1205", "ISBN supplied is not available in Books Collection!");
        assertCollection(session, original);
    }

    @Test(description = "Reject removal of a catalog book outside the user's collection")
    public void shouldRejectRemovingUnownedBook() {
        Session session = registerAndAuthenticate();
        List<Book> catalog = getCatalog(session);
        Book owned = catalog.get(0);
        Book unowned = catalog.get(1);
        addBook(session, owned);

        Response removal = session.store().removeBook(session.userId(), unowned.isbn());
        assertApiError(removal, "1206", "ISBN supplied is not available in User's Collection!");
        assertCollection(session, owned);
    }

    @Test(description = "Reject deletion of User 2 with User 1's token and preserve both accounts")
    public void shouldRejectDeletingAnotherUser() {
        Session first = registerAndAuthenticate();
        Session second = registerAndAuthenticate();
        assertNotEquals(first.userId(), second.userId(), "Expected two distinct accounts");

        Allure.step("Verify User 1 can access their own account", () -> assertCollection(first));
        Allure.step(
                "Attempt to delete User 2 with User 1's token",
                () -> {
                    first.account()
                            .deleteUser(second.userId())
                            .then()
                            .spec(ApiSpecs.json(401))
                            .body("code", notNullValue())
                            .body("message", containsStringIgnoringCase("not authorized"));
                });
        Allure.step(
                "Verify User 2 still has access to their account", () -> assertCollection(second));
        Allure.step("Verify User 1's account is unchanged", () -> assertCollection(first));
    }

    private Session registerAndAuthenticate() {
        Credentials credentials = BookStoreData.newUser();
        AccountClient accounts = new AccountClient(apiConfig());
        User user =
                Allure.step(
                        "Register a user with an empty collection",
                        () -> {
                            Response response = accounts.createUser(credentials);
                            response.then().spec(ApiSpecs.json(201));
                            User created = response.as(User.class);
                            assertTrue(
                                    created.userId() != null && !created.userId().isBlank(),
                                    "Missing user ID");
                            onCleanup(() -> deleteUser(credentials, created.userId()));
                            assertEquals(created.username(), credentials.userName());
                            assertEquals(
                                    created.books(), List.of(), "A new collection must be empty");
                            return created;
                        });

        return Allure.step(
                "Authenticate the new user and verify authorization",
                () -> {
                    Response response = accounts.generateToken(credentials);
                    response.then()
                            .spec(ApiSpecs.json(200))
                            .body("status", equalTo("Success"))
                            .body("result", equalTo("User authorized successfully."));
                    String token = response.path("token");
                    assertTrue(token != null && !token.isBlank(), "Missing access token");
                    String expires = response.path("expires");
                    assertNotNull(expires, "Missing token expiration");
                    assertTrue(Instant.parse(expires).isAfter(Instant.now()), "Token has expired");
                    accounts.authorized(credentials)
                            .then()
                            .spec(ApiSpecs.json(200))
                            .body(equalTo("true"));
                    return new Session(
                            user.userId(),
                            user.username(),
                            new AccountClient(apiConfig(), token),
                            new BookStoreClient(apiConfig(), token));
                });
    }

    private List<Book> getCatalog(Session session) {
        return Allure.step(
                "Get the catalog and select books with distinct ISBNs",
                () -> {
                    Response response = session.store().getBooks();
                    response.then().spec(ApiSpecs.json(200));
                    List<Book> books = response.jsonPath().getList("books", Book.class);
                    assertNotNull(books, "Missing catalog");
                    assertTrue(books.size() >= 2, "Expected at least two books");
                    for (Book book : books) {
                        assertTrue(book.isbn() != null && !book.isbn().isBlank(), "Missing ISBN");
                        assertTrue(
                                book.title() != null && !book.title().isBlank(), "Missing title");
                        assertTrue(
                                book.author() != null && !book.author().isBlank(),
                                "Missing author");
                    }
                    assertEquals(
                            books.stream().map(Book::isbn).distinct().count(),
                            (long) books.size(),
                            "Duplicate ISBNs in the catalog");
                    return books;
                });
    }

    private void addBook(Session session, Book book) {
        Allure.step(
                "Add " + book.title() + " to the collection",
                () -> {
                    session.store()
                            .addBook(session.userId(), book.isbn())
                            .then()
                            .spec(ApiSpecs.json(201))
                            .body("books.isbn", contains(book.isbn()));
                });
    }

    private void assertCollection(Session session, Book... expected) {
        Allure.step(
                "Read the user back and verify the complete collection",
                () -> {
                    Response response = session.account().getUser(session.userId());
                    response.then().spec(ApiSpecs.json(200));
                    assertUser(session, response.as(User.class), List.of(expected));
                });
    }

    private void assertUser(Session session, User actual, List<Book> expected) {
        assertEquals(actual.userId(), session.userId(), "Wrong user ID");
        assertEquals(actual.username(), session.username(), "Wrong username");
        assertEquals(actual.books(), expected, "Unexpected collection");
    }

    private void assertApiError(Response response, String code, String message) {
        response.then()
                .spec(ApiSpecs.json(400))
                .body("code", equalTo(code))
                .body("message", equalTo(message));
    }

    private void deleteUser(Credentials credentials, String userId) {
        // Cleanup must also work if the authentication assertions failed.
        String token =
                new AccountClient(apiConfig())
                        .generateToken(credentials)
                        .then()
                        .spec(ApiSpecs.json(200))
                        .extract()
                        .path("token");
        new AccountClient(apiConfig(), token).deleteUser(userId).then().spec(ApiSpecs.noContent());
    }
}
