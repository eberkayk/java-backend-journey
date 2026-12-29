package com.eberkayk.orderapi;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record UpdateStockRequest(@Positive @NotNull Integer amount) {
}
