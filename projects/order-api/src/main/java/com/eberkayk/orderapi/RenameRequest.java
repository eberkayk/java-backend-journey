package com.eberkayk.orderapi;

import jakarta.validation.constraints.NotBlank;

public record RenameRequest(@NotBlank String name) {
}
