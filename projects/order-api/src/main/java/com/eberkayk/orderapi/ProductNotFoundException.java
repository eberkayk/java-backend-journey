package com.eberkayk.orderapi;

public class ProductNotFoundException extends RuntimeException {
    public ProductNotFoundException(int id) {
        super("Product not found: " + id);
    }
}
