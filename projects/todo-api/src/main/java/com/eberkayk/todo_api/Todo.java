package com.eberkayk.todo_api;

public record Todo(int userId, int id, String title, boolean completed) {
}
