package com.eberkayk.randevu_api;

import jakarta.validation.constraints.NotBlank;

public record CreateBarberRequest(@NotBlank String name) {
}
