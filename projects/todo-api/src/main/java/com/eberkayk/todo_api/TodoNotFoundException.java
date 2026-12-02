package com.eberkayk.todo_api;

public class TodoNotFoundException extends RuntimeException {
    public TodoNotFoundException(int id) {
        super("Todo not found: " + id);
    }
}
