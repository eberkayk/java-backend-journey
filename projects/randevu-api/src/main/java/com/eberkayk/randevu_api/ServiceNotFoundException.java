package com.eberkayk.randevu_api;

public class ServiceNotFoundException extends RuntimeException {
    public ServiceNotFoundException(int id) {
        super("Service not found: " + id);
    }
}
