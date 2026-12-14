package me.niteshh.locationtracker.shared.exception;

import org.springframework.http.HttpStatus;

public class InvalidRadiusException extends DomainException {

    public InvalidRadiusException(int radiusMeters, int min, int max) {
        super("radiusMeters must be between " + min + " and " + max + ", got " + radiusMeters);
    }

    @Override
    public String errorCode() {
        return "INVALID_RADIUS";
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.BAD_REQUEST;
    }
}
