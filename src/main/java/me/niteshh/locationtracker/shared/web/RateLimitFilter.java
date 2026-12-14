package me.niteshh.locationtracker.shared.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import me.niteshh.locationtracker.shared.config.PingoProperties;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Distributed, fixed-window rate limiter backed by Redis (INCR + EXPIRE), so
 * it works correctly across multiple app instances (Section 5.2). Only
 * {@code /api/*} is limited. Login and register get the tighter password
 * guessing limit (refresh tokens are 256-bit random and do not need it). A
 * production build should swap this for Bucket4j's Redis-backed token bucket,
 * which additionally smooths bursts.
 *
 * <p>Bucketed by client IP (this filter runs before {@code JwtAuthenticationFilter},
 * so the user id isn't available yet). That is the connection's remote address:
 * {@code X-Forwarded-For} is honoured only through
 * {@code server.forward-headers-strategy}, which trusts it from private-network
 * proxies alone. Reading the header directly let any client dodge the limit.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Set<String> CREDENTIAL_PATHS = Set.of("/api/v1/auth/login", "/api/v1/auth/register",
            "/api/v1/users/me/password");
    private static final String ACCOUNT_PATH = "/api/v1/users/me";

    private final StringRedisTemplate redis;
    private final PingoProperties properties;

    public RateLimitFilter(StringRedisTemplate redis, PingoProperties properties) {
        this.redis = redis;
        this.properties = properties;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !path(request).startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = path(request);
        // Both ask for the password, so a stolen access token cannot be used to guess it quickly.
        boolean isAuth = CREDENTIAL_PATHS.contains(path)
                || (ACCOUNT_PATH.equals(path) && "DELETE".equalsIgnoreCase(request.getMethod()));
        int limit = isAuth ? properties.getRateLimit().getAuthRequestsPerMinute()
                : properties.getRateLimit().getApiRequestsPerMinute();

        long windowMinute = Instant.now().getEpochSecond() / 60;
        String bucket = isAuth ? "auth" : "api";
        String key = "ratelimit:%s:%s:%d".formatted(bucket, request.getRemoteAddr(), windowMinute);

        Long count = redis.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redis.expire(key, Duration.ofMinutes(2));
        }

        if (count != null && count > limit) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"RATE_LIMIT_EXCEEDED\",\"message\":\"Too many requests, slow down.\"}");
            return;
        }

        chain.doFilter(request, response);
    }

    /** The decoded path, so percent-encoding a letter cannot move a request to a looser limit. */
    private static String path(HttpServletRequest request) {
        String pathInfo = request.getPathInfo();
        return pathInfo == null ? request.getServletPath() : request.getServletPath() + pathInfo;
    }
}
