package com.capcade.qa.be.models;

public record Credentials(String userName, String password) {
    @Override
    public String toString() {
        return "Credentials[userName=" + userName + ", password=<redacted>]";
    }
}
