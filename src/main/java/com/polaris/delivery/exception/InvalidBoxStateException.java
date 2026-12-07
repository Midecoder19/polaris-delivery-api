package com.polaris.delivery.exception;

/**
 * Thrown when a box state transition is not allowed.
 */
public class InvalidBoxStateException extends RuntimeException {

    public InvalidBoxStateException(String message) {
        super(message);
    }
}
