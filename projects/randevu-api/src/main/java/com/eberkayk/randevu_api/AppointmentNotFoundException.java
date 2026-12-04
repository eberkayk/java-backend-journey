package com.eberkayk.randevu_api;

public class AppointmentNotFoundException extends RuntimeException {
    public AppointmentNotFoundException(int id) {
        super("Appointment not found: " + id);
    }
}
