package me.niteshh.locationtracker.notification.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

/** One delivery attempt to one device for one trigger -- Section 6/9. */
@Entity
@Table(name = "notification_deliveries")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NotificationDelivery {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "trigger_id", nullable = false)
    private UUID triggerId;

    @Column(name = "device_id", nullable = false)
    private UUID deviceId;

    @Column(nullable = false, length = 20)
    private String channel; // web_push | fcm

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeliveryStatus status;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    public static NotificationDelivery success(UUID triggerId, UUID deviceId, String channel) {
        NotificationDelivery d = new NotificationDelivery();
        d.triggerId = triggerId;
        d.deviceId = deviceId;
        d.channel = channel;
        d.status = DeliveryStatus.SENT;
        d.sentAt = Instant.now();
        return d;
    }

    public static NotificationDelivery failure(UUID triggerId, UUID deviceId, String channel, String errorMessage) {
        NotificationDelivery d = new NotificationDelivery();
        d.triggerId = triggerId;
        d.deviceId = deviceId;
        d.channel = channel;
        d.status = DeliveryStatus.FAILED;
        d.errorMessage = errorMessage;
        return d;
    }
}
