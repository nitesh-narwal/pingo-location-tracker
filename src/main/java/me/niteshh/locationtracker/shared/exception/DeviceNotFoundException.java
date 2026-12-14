package me.niteshh.locationtracker.shared.exception;

import java.util.UUID;
import org.springframework.http.HttpStatus;

public class DeviceNotFoundException extends DomainException {

    public DeviceNotFoundException(UUID id) {
        super("Device with id " + id + " was not found");
    }

    @Override
    public String errorCode() {
        return "DEVICE_NOT_FOUND";
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.NOT_FOUND;
    }
}
