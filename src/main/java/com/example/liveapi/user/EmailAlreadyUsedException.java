package com.example.liveapi.user;

public class EmailAlreadyUsedException extends RuntimeException {

    private final String email;

    public EmailAlreadyUsedException(String email) {
        super("Email '" + email + "' is already in use");
        this.email = email;
    }

    public String getEmail() {
        return email;
    }
}
