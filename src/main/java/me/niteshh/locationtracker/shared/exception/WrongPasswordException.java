package me.niteshh.locationtracker.shared.exception;

import org.springframework.http.HttpStatus;

/** The password given to confirm a sensitive action is wrong. Not a 401: the session itself is fine. */
public class WrongPasswordException extends DomainException {

    public WrongPasswordException() {
        super("The password is wrong");
    }

    @Override
    public String errorCode() {
        return "WRONG_PASSWORD";
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.FORBIDDEN;
    }
}
