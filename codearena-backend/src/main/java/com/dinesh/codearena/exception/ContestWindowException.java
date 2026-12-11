package com.dinesh.codearena.exception;

/**
 * Thrown when an action is attempted outside an active contest's allowed time window.
 */
public class ContestWindowException extends RuntimeException {

    public ContestWindowException(String message) {
        super(message);
    }

    public ContestWindowException(String message, Throwable cause) {
        super(message, cause);
    }
}

