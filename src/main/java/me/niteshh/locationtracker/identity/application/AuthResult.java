package me.niteshh.locationtracker.identity.application;

import java.time.Instant;
import me.niteshh.locationtracker.identity.domain.User;

public record AuthResult(String accessToken, String refreshToken, Instant refreshTokenExpiresAt, User user) {
}
