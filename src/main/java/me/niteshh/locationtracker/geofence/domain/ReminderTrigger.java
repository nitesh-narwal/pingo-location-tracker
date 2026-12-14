package me.niteshh.locationtracker.geofence.domain;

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

/** One row per genuine (deduplicated) geofence entry -- Section 6 / Section 9. */
@Entity
@Table(name = "reminder_triggers")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReminderTrigger {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "reminder_id", nullable = false)
    private UUID reminderId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "dedup_key", nullable = false, unique = true, length = 150)
    private String dedupKey;

    @Column(name = "distance_meters", nullable = false)
    private double distanceMeters;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TriggerStatus status = TriggerStatus.PENDING;

    @Column(name = "triggered_at", nullable = false)
    private Instant triggeredAt = Instant.now();

    public ReminderTrigger(UUID reminderId, UUID userId, String dedupKey, double distanceMeters) {
        this.reminderId = reminderId;
        this.userId = userId;
        this.dedupKey = dedupKey;
        this.distanceMeters = distanceMeters;
        this.triggeredAt = Instant.now();
    }
}
