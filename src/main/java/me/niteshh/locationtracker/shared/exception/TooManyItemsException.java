package me.niteshh.locationtracker.shared.exception;

import org.springframework.http.HttpStatus;

public class TooManyItemsException extends DomainException {

    public TooManyItemsException(int max) {
        super("A reminder cannot have more than " + max + " items");
    }

    @Override
    public String errorCode() {
        return "TOO_MANY_ITEMS";
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.BAD_REQUEST;
    }
}
