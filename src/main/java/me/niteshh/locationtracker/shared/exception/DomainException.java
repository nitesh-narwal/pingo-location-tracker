package me.niteshh.locationtracker.shared.exception;

import org.springframework.http.HttpStatus;

/**
 * Base type for every business-rule exception in the system. The global
 * {@link GlobalExceptionHandler} maps these to the standard error envelope
 * described in pingo-architecture.md Section 5.2.
 */
public abstract class DomainException extends RuntimeException {

    protected DomainException(String message) {
        super(message);
    }

    public abstract String errorCode();

    public abstract HttpStatus status();
}
