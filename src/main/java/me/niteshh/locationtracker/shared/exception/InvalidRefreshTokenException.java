package me.niteshh.locationtracker.shared.exception;

import org.springframework.http.HttpStatus;

public class InvalidRefreshTokenException extends DomainException {

    public InvalidRefreshTokenException() {
        super("Refresh token is missing, expired, or invalid");
    }

    @Override
    public String errorCode() {
        return "INVALID_REFRESH_TOKEN";
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.UNAUTHORIZED;
    }
}
