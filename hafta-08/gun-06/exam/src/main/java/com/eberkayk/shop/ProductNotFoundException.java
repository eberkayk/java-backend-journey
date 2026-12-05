package com.eberkayk.shop;

public class ProductNotFoundException extends RuntimeException {
    public ProductNotFoundException(int id) {
        super("Product not found: " + id);
    }
}
