package me.niteshh.locationtracker.notification;

import java.util.UUID;

public record NotificationFailed(UUID deliveryId, UUID deviceId, UUID triggerId, String reason) {
}
