package com.capcade.qa.be.models;

import com.fasterxml.jackson.annotation.JsonAlias;
import java.util.List;

public record User(@JsonAlias("userID") String userId, String username, List<Book> books) {}
