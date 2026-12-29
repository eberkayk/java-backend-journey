package com.eberkayk.orderapi;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateOrderRequest(@NotNull Integer productId, @Positive @NotNull Integer quantity) {
}
