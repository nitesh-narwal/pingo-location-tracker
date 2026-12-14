package me.niteshh.locationtracker.identity.interfaces.dto;

import me.niteshh.locationtracker.identity.application.AuthResult;

public record AuthResponse(String accessToken, UserResponse user) {
    public static AuthResponse from(AuthResult result) {
        return new AuthResponse(result.accessToken(), UserResponse.from(result.user()));
    }
}
