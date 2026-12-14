package me.niteshh.locationtracker.shared.exception;

import org.springframework.http.HttpStatus;

public class AuthenticationFailedException extends DomainException {

    public AuthenticationFailedException() {
        super("Invalid email or password");
    }

    @Override
    public String errorCode() {
        return "INVALID_CREDENTIALS";
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.UNAUTHORIZED;
    }
}
