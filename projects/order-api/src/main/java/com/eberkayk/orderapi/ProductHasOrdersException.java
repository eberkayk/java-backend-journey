package com.eberkayk.orderapi;

public class ProductHasOrdersException extends RuntimeException {
    public ProductHasOrdersException(int id) {
        super("Product has orders: " + id);
    }
}
