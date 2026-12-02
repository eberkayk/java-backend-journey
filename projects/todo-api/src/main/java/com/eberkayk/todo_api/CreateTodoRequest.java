package com.eberkayk.todo_api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record CreateTodoRequest(@NotBlank String title, @Positive int userId) {
}
