package com.dinesh.codearena.exception;

/**
 * Thrown when a client request violates domain validation rules.
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }

    public BadRequestException(String message, Throwable cause) {
        super(message, cause);
    }
}

