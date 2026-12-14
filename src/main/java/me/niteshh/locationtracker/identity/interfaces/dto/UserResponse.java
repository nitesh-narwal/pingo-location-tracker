package me.niteshh.locationtracker.identity.interfaces.dto;

import java.util.UUID;
import me.niteshh.locationtracker.identity.domain.User;

public record UserResponse(UUID id, String email, String fullName, String role, boolean emailVerified) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(),
                user.getRole().name(), user.isEmailVerified());
    }
}
