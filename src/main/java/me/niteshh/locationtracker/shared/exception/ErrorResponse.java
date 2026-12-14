package me.niteshh.locationtracker.shared.exception;

import java.time.Instant;

/** Standard error envelope -- see pingo-architecture.md Section 5.2 / Section 10. */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        String traceId) {
}
