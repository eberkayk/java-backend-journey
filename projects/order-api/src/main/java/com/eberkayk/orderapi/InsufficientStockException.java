package com.eberkayk.orderapi;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(int id) {
        super("Stock is insufficient: " + id);
    }
}
