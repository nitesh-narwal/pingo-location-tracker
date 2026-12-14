package me.niteshh.locationtracker.shared.security;

import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Reads the authenticated user id (set by {@link JwtAuthenticationFilter}) off the security context. */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static UUID id() {
        UUID id = idOrNull();
        if (id == null) {
            throw new IllegalStateException("No authenticated user in the current security context");
        }
        return id;
    }

    public static UUID idOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof UUID id)) {
            return null;
        }
        return id;
    }
}
