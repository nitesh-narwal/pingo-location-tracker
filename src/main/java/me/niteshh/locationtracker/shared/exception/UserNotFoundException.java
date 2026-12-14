package me.niteshh.locationtracker.shared.exception;

import java.util.UUID;
import org.springframework.http.HttpStatus;

public class UserNotFoundException extends DomainException {

    public UserNotFoundException(UUID id) {
        super("User with id " + id + " was not found");
    }

    @Override
    public String errorCode() {
        return "USER_NOT_FOUND";
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.NOT_FOUND;
    }
}
