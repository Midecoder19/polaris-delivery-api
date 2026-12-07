package com.polaris.delivery.exception;

/**
 * Thrown when a requested box does not exist.
 */
public class BoxNotFoundException extends RuntimeException {

    public BoxNotFoundException(String message) {
        super(message);
    }
}
