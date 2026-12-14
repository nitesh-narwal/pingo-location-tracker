package me.niteshh.locationtracker.device;

import java.util.UUID;

/** Published when a device/push-token is registered. Section 3 (Device & Sync). */
public record DeviceRegistered(UUID deviceId, UUID userId, String platform, String pushProvider) {
}
