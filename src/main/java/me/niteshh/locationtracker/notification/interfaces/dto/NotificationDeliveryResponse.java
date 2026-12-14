package me.niteshh.locationtracker.notification.interfaces.dto;

import java.time.Instant;
import java.util.UUID;
import me.niteshh.locationtracker.notification.domain.NotificationDelivery;

public record NotificationDeliveryResponse(
        UUID id,
        UUID triggerId,
        UUID deviceId,
        String channel,
        String status,
        Instant sentAt,
        Instant deliveredAt) {

    public static NotificationDeliveryResponse from(NotificationDelivery d) {
        return new NotificationDeliveryResponse(d.getId(), d.getTriggerId(), d.getDeviceId(),
                d.getChannel(), d.getStatus().name(), d.getSentAt(), d.getDeliveredAt());
    }
}
