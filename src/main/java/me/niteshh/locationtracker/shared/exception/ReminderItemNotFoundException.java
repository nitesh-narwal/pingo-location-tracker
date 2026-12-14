package me.niteshh.locationtracker.shared.exception;

import java.util.UUID;
import org.springframework.http.HttpStatus;

public class ReminderItemNotFoundException extends DomainException {

    public ReminderItemNotFoundException(UUID id) {
        super("Reminder item with id " + id + " was not found");
    }

    @Override
    public String errorCode() {
        return "REMINDER_ITEM_NOT_FOUND";
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.NOT_FOUND;
    }
}
