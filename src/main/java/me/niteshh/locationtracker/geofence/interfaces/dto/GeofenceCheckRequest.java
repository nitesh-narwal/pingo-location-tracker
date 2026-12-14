package me.niteshh.locationtracker.geofence.interfaces.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * {@code reminderId} is optional and currently informational only (accepted
 * for forward-compatibility with a future Android background-worker caller
 * that already knows which geofence fired, per Section 18) -- the server
 * always re-evaluates the full enabled-reminder set for the caller rather
 * than trusting the client's claim, since it's the authoritative check.
 */
public record GeofenceCheckRequest(
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        UUID reminderId,
        @Size(max = 64) String timeZone) {
}
