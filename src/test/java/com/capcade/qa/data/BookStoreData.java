package com.capcade.qa.data;

import com.capcade.qa.be.models.Credentials;
import java.util.UUID;

public final class BookStoreData {
    public static final String UNKNOWN_ISBN = "0000000000000";

    private BookStoreData() {}

    public static Credentials newUser() {
        String username = "qa" + UUID.randomUUID().toString().replace("-", "");
        String password = "Qa1!" + UUID.randomUUID().toString().replace("-", "");
        return new Credentials(username, password);
    }
}
