package com.polaris.delivery.exception;

/**
 * Thrown when the total item weight would exceed the box weight limit.
 */
public class WeightLimitExceededException extends RuntimeException {

    public WeightLimitExceededException(String message) {
        super(message);
    }
}
