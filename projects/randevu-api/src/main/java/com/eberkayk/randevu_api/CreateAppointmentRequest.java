package com.eberkayk.randevu_api;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record CreateAppointmentRequest(@NotBlank String customerName, @NotNull @Future LocalDateTime startTime, @NotNull Integer barberId) {
}
