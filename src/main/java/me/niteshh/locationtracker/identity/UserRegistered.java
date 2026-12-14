package me.niteshh.locationtracker.identity;

import java.util.UUID;

/** Published after a user successfully registers. Section 3 (Identity & Access). */
public record UserRegistered(UUID userId, String email) {
}
