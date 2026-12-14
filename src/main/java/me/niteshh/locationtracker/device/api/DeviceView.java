package me.niteshh.locationtracker.device.api;

import java.util.UUID;

public record DeviceView(UUID id, UUID userId, String pushToken, String pushProvider) {
}
