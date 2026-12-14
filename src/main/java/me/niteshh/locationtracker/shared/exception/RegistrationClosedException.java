package me.niteshh.locationtracker.shared.exception;

import org.springframework.http.HttpStatus;

public class RegistrationClosedException extends DomainException {

    public RegistrationClosedException() {
        super("This server is not accepting new accounts");
    }

    @Override
    public String errorCode() {
        return "REGISTRATION_CLOSED";
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.FORBIDDEN;
    }
}
