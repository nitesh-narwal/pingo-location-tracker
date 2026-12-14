package me.niteshh.locationtracker.shared.exception;

import org.springframework.http.HttpStatus;

public class InvalidTimeWindowException extends DomainException {

    public InvalidTimeWindowException() {
        super("activeFrom and activeUntil must be given together");
    }

    @Override
    public String errorCode() {
        return "INVALID_TIME_WINDOW";
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.BAD_REQUEST;
    }
}
