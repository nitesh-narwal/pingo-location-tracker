package me.niteshh.locationtracker.notification;

import java.util.UUID;

public record NotificationSent(UUID deliveryId, UUID deviceId, UUID triggerId) {
}
