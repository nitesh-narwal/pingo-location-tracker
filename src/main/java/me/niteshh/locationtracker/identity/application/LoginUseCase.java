package me.niteshh.locationtracker.identity.application;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import me.niteshh.locationtracker.identity.UserLoggedIn;
import me.niteshh.locationtracker.identity.domain.RefreshToken;
import me.niteshh.locationtracker.identity.domain.User;
import me.niteshh.locationtracker.identity.infrastructure.RefreshTokenRepository;
import me.niteshh.locationtracker.identity.infrastructure.UserRepository;
import me.niteshh.locationtracker.shared.config.PingoProperties;
import me.niteshh.locationtracker.shared.exception.AuthenticationFailedException;
import me.niteshh.locationtracker.shared.security.JwtService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoginUseCase {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final PingoProperties properties;
    private final ApplicationEventPublisher events;

    public LoginUseCase(UserRepository userRepository, RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder, JwtService jwtService, PingoProperties properties,
            ApplicationEventPublisher events) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.properties = properties;
        this.events = events;
    }

    @Transactional
    public AuthResult login(String email, String rawPassword, UUID deviceId) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .filter(User::isActive)
                .orElseThrow(AuthenticationFailedException::new);

        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new AuthenticationFailedException();
        }

        AuthResult result = issueTokens(user, deviceId);
        events.publishEvent(new UserLoggedIn(user.getId(), Instant.now()));
        return result;
    }

    /** Also used by RefreshTokenUseCase to mint the next token pair after rotation. */
    AuthResult issueTokens(User user, UUID deviceId) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), List.of(user.getRole().name()));

        String rawRefreshToken = jwtService.generateOpaqueRefreshToken();
        Instant expiresAt = Instant.now().plus(properties.getJwt().getRefreshTokenTtlDays(), ChronoUnit.DAYS);
        RefreshToken refreshToken = new RefreshToken(user.getId(), deviceId, jwtService.hashToken(rawRefreshToken), expiresAt);
        refreshTokenRepository.save(refreshToken);

        return new AuthResult(accessToken, rawRefreshToken, expiresAt, user);
    }
}
