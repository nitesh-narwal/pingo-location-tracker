package me.niteshh.locationtracker.identity;

import java.time.Instant;
import java.util.UUID;

/** Published after a successful login. Section 3 (Identity & Access). */
public record UserLoggedIn(UUID userId, Instant at) {
}
