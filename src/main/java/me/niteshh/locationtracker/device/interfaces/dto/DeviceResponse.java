package me.niteshh.locationtracker.device.interfaces.dto;

import java.time.Instant;
import java.util.UUID;
import me.niteshh.locationtracker.device.domain.Device;

public record DeviceResponse(UUID id, String platform, String pushProvider, boolean active, Instant lastSeenAt) {
    public static DeviceResponse from(Device device) {
        return new DeviceResponse(device.getId(), device.getPlatform().name(),
                device.getPushProvider().name(), device.isActive(), device.getLastSeenAt());
    }
}
