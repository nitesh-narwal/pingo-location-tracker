package me.niteshh.locationtracker.shared.exception;

import java.util.UUID;
import org.springframework.http.HttpStatus;

public class ReminderNotFoundException extends DomainException {

    public ReminderNotFoundException(UUID id) {
        super("Reminder with id " + id + " was not found");
    }

    @Override
    public String errorCode() {
        return "REMINDER_NOT_FOUND";
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.NOT_FOUND;
    }
}
