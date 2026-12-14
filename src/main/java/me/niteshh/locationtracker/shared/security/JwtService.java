package me.niteshh.locationtracker.shared.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.security.KeyPair;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import me.niteshh.locationtracker.shared.config.PingoProperties;
import org.springframework.stereotype.Service;

/**
 * Issues/validates the stateless JWT access token, and generates + hashes
 * the opaque refresh token. See Section 7.
 */
@Service
public class JwtService {

    private static final String ROLES_CLAIM = "roles";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final KeyPair keyPair;
    private final PingoProperties properties;

    public JwtService(KeyPair jwtSigningKeyPair, PingoProperties properties) {
        this.keyPair = jwtSigningKeyPair;
        this.properties = properties;
    }

    public String generateAccessToken(UUID userId, String email, List<String> roles) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("email", email)
                .claim(ROLES_CLAIM, roles)
                .issuer(properties.getJwt().getIssuer())
                .issuedAt(java.util.Date.from(now))
                .expiration(java.util.Date.from(now.plus(properties.getJwt().getAccessTokenTtlMinutes(), ChronoUnit.MINUTES)))
                .signWith(keyPair.getPrivate(), Jwts.SIG.RS256)
                .compact();
    }

    public Optional<Claims> parse(String token) {
        try {
            return Optional.of(Jwts.parser()
                    .verifyWith(keyPair.getPublic())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    @SuppressWarnings("unchecked")
    public List<String> rolesOf(Claims claims) {
        Object roles = claims.get(ROLES_CLAIM);
        return roles instanceof List<?> list ? (List<String>) list : List.of();
    }

    /** Opaque, random 256-bit refresh token (Section 7) -- not a JWT, stored hashed. */
    public String generateOpaqueRefreshToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** SHA-256 hash of a refresh token for at-rest storage (never store plaintext). */
    public String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
