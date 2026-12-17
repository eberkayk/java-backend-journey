package com.eberkayk.library;

public class AuthorNotFoundException extends RuntimeException {
    public AuthorNotFoundException(int id) {
        super("Author not found: " + id);
    }
}
