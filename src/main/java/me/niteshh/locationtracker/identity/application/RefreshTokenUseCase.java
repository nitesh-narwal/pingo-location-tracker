package me.niteshh.locationtracker.identity.application;

import java.util.UUID;
import me.niteshh.locationtracker.identity.domain.RefreshToken;
import me.niteshh.locationtracker.identity.domain.User;
import me.niteshh.locationtracker.identity.infrastructure.RefreshTokenRepository;
import me.niteshh.locationtracker.identity.infrastructure.UserRepository;
import me.niteshh.locationtracker.shared.exception.InvalidRefreshTokenException;
import me.niteshh.locationtracker.shared.exception.RefreshTokenReuseDetectedException;
import me.niteshh.locationtracker.shared.security.JwtService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rotates a refresh token: the presented token is revoked and a new one
 * issued, linked via {@code replacedById}. If the presented token was
 * *already* revoked, that's reuse of a stolen/rotated token -- the entire
 * family is revoked and the caller must re-authenticate. See Section 7.
 */
@Service
public class RefreshTokenUseCase {

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final LoginUseCase loginUseCase;

    public RefreshTokenUseCase(RefreshTokenRepository refreshTokenRepository, UserRepository userRepository,
            JwtService jwtService, LoginUseCase loginUseCase) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.loginUseCase = loginUseCase;
    }

    // noRollbackFor: the family revocation below has to survive the exception that reports it.
    @Transactional(noRollbackFor = RefreshTokenReuseDetectedException.class)
    public AuthResult refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new InvalidRefreshTokenException();
        }
        String hash = jwtService.hashToken(rawRefreshToken);
        RefreshToken token = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(InvalidRefreshTokenException::new);

        if (token.isRevoked()) {
            // Reuse of an already-rotated token: treat as theft, kill the whole family.
            refreshTokenRepository.revokeAllActiveForUser(token.getUserId());
            throw new RefreshTokenReuseDetectedException();
        }
        if (token.isExpired()) {
            throw new InvalidRefreshTokenException();
        }

        User user = userRepository.findById(token.getUserId())
                .filter(User::isActive)
                .orElseThrow(InvalidRefreshTokenException::new);

        AuthResult result = loginUseCase.issueTokens(user, token.getDeviceId());

        // Link rotation: find the just-minted token row by its hash to record replacedById.
        String newHash = jwtService.hashToken(result.refreshToken());
        refreshTokenRepository.findByTokenHash(newHash).ifPresent(newToken -> token.revoke(newToken.getId()));
        if (token.getRevokedAt() == null) {
            token.revoke();
        }

        return result;
    }
}
