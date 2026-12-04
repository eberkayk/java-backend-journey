package com.eberkayk.randevu_api;

import java.time.LocalDateTime;

public class AppointmentConflictException extends RuntimeException {
    public AppointmentConflictException(LocalDateTime startTime) {
        super("Slot already taken: " + startTime);
    }
}
