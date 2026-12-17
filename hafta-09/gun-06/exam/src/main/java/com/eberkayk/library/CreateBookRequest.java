package com.eberkayk.library;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateBookRequest(@NotBlank String title, @NotBlank String isbn, @NotNull Integer authorId) {
}
