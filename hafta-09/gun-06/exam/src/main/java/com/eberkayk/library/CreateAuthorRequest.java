package com.eberkayk.library;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;

public record CreateAuthorRequest(@NotBlank String name) {
}
