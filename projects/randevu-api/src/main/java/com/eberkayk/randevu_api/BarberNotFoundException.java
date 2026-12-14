package com.eberkayk.randevu_api;

public class BarberNotFoundException extends RuntimeException {
    public BarberNotFoundException(int id) {
        super("Barber not found: " + id);
    }
}
