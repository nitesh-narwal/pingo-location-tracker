package me.niteshh.locationtracker.device.domain;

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
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

/**
 * Unified device concept shared by web and (later) Android/iOS -- this is
 * what lets push-token registration and multi-device fan-out already be
 * modeled generically, per Section 6 / Section 14.
 */
@Entity
@Table(name = "devices")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Device {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Platform platform;

    @Column(name = "push_token", nullable = false, length = 1000)
    private String pushToken;

    @Enumerated(EnumType.STRING)
    @Column(name = "push_provider", nullable = false)
    private PushProvider pushProvider;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Device(UUID userId, Platform platform, String pushToken, PushProvider pushProvider) {
        this.userId = userId;
        this.platform = platform;
        this.pushToken = pushToken;
        this.pushProvider = pushProvider;
        this.lastSeenAt = Instant.now();
    }

    public void deactivate() {
        this.active = false;
    }

    public void touch() {
        this.lastSeenAt = Instant.now();
    }
}
