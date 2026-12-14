package me.niteshh.locationtracker.identity.interfaces;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import me.niteshh.locationtracker.identity.application.AuthResult;
import me.niteshh.locationtracker.shared.config.PingoProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * The refresh token lives in an httpOnly, Secure, SameSite=Strict cookie
 * (never localStorage) -- Section 7 / Section 12. A second, non-httpOnly
 * "csrfToken" cookie is set alongside it; the SPA reads that value and echoes
 * it back as {@code X-CSRF-Token} on refresh/logout, giving a double-submit
 * CSRF check for the one endpoint that's authenticated via cookie instead of
 * the Authorization header.
 */
@Component
public class RefreshCookieUtil {

    public static final String REFRESH_COOKIE = "refreshToken";
    public static final String CSRF_COOKIE = "csrfToken";
    public static final String CSRF_HEADER = "X-CSRF-Token";

    private final PingoProperties properties;

    public RefreshCookieUtil(PingoProperties properties) {
        this.properties = properties;
    }

    public ResponseCookie refreshCookie(String value, Instant expiresAt) {
        return ResponseCookie.from(REFRESH_COOKIE, value == null ? "" : value)
                .httpOnly(true)
                .secure(properties.getCookie().isSecure())
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(value == null ? Duration.ZERO : Duration.between(Instant.now(), expiresAt))
                .build();
    }

    public ResponseCookie csrfCookie(String value, Instant expiresAt) {
        return ResponseCookie.from(CSRF_COOKIE, value == null ? "" : value)
                .httpOnly(false)
                .secure(properties.getCookie().isSecure())
                .sameSite("Strict")
                // "/" so the page's own script can read it: document.cookie hides other paths.
                .path("/")
                .maxAge(value == null ? Duration.ZERO : Duration.between(Instant.now(), expiresAt))
                .build();
    }

    /** Headers that hand a freshly issued session to the browser. */
    public HttpHeaders sessionHeaders(AuthResult result) {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.SET_COOKIE,
                refreshCookie(result.refreshToken(), result.refreshTokenExpiresAt()).toString());
        headers.add(HttpHeaders.SET_COOKIE,
                csrfCookie(UUID.randomUUID().toString(), result.refreshTokenExpiresAt()).toString());
        return headers;
    }

    /** Headers that remove the session cookies. */
    public HttpHeaders clearedHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.SET_COOKIE, refreshCookie(null, Instant.now()).toString());
        headers.add(HttpHeaders.SET_COOKIE, csrfCookie(null, Instant.now()).toString());
        return headers;
    }

    public String readRefreshToken(HttpServletRequest request) {
        return readCookie(request, REFRESH_COOKIE);
    }

    public boolean csrfValid(HttpServletRequest request) {
        String cookieValue = readCookie(request, CSRF_COOKIE);
        String headerValue = request.getHeader(CSRF_HEADER);
        return cookieValue != null && cookieValue.equals(headerValue);
    }

    private String readCookie(HttpServletRequest request, String name) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
