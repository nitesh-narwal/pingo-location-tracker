package me.niteshh.locationtracker.identity.application;

import me.niteshh.locationtracker.identity.domain.RefreshToken;
import me.niteshh.locationtracker.identity.infrastructure.RefreshTokenRepository;
import me.niteshh.locationtracker.shared.security.JwtService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LogoutUseCase {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;

    public LogoutUseCase(RefreshTokenRepository refreshTokenRepository, JwtService jwtService) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(jwtService.hashToken(rawRefreshToken))
                .filter(t -> !t.isRevoked())
                .ifPresent(RefreshToken::revoke);
    }
}
