package com.example.webshop;

/** Thrown for an unknown product id; {@link ApiExceptionHandler} maps it to HTTP 404. */
public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(long id) {
        super("Product " + id + " not found");
    }
}
