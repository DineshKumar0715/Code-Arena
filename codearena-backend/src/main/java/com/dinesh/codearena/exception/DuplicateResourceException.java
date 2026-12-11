package com.dinesh.codearena.exception;

/**
 * Thrown when attempting to create a resource that conflicts with an existing unique record.
 */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }

    public DuplicateResourceException(String message, Throwable cause) {
        super(message, cause);
    }
}

