package com.eberkayk.randevu_api;

import java.time.LocalDateTime;

public record Appointment(int id, String customerName, LocalDateTime startTime) {
}
