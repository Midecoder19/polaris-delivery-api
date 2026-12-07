package com.polaris.delivery.exception;

/**
 * Thrown when a box txref already exists.
 */
public class DuplicateTxrefException extends RuntimeException {

    public DuplicateTxrefException(String message) {
        super(message);
    }
}
