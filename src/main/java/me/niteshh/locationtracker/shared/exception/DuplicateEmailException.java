package me.niteshh.locationtracker.shared.exception;

import org.springframework.http.HttpStatus;

public class DuplicateEmailException extends DomainException {

    public DuplicateEmailException(String email) {
        super("An account with email " + email + " already exists");
    }

    @Override
    public String errorCode() {
        return "EMAIL_ALREADY_REGISTERED";
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.CONFLICT;
    }
}
