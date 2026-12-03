package com.eberkayk.todo_api;

import jakarta.validation.constraints.NotBlank;

public record UpdateTodoRequest(@NotBlank String title, boolean completed) {
}
