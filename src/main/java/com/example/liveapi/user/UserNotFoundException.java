package com.example.liveapi.user;

public class UserNotFoundException extends RuntimeException {

    private final Long id;

    public UserNotFoundException(Long id) {
        super("User " + id + " not found");
        this.id = id;
    }

    public Long getId() {
        return id;
    }
}
