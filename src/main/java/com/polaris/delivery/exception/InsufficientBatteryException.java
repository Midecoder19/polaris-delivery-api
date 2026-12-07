package com.polaris.delivery.exception;

/**
 * Thrown when a box battery is too low to begin loading.
 */
public class InsufficientBatteryException extends RuntimeException {

    public InsufficientBatteryException(String message) {
        super(message);
    }
}
