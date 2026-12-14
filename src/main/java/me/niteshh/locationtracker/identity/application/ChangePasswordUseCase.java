package me.niteshh.locationtracker.identity.application;

import java.util.UUID;
import me.niteshh.locationtracker.identity.domain.User;
import me.niteshh.locationtracker.identity.infrastructure.RefreshTokenRepository;
import me.niteshh.locationtracker.identity.infrastructure.UserRepository;
import me.niteshh.locationtracker.shared.exception.UserNotFoundException;
import me.niteshh.locationtracker.shared.exception.WrongPasswordException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sets a new password and ends every other session: a stolen refresh token must not survive
 * the password change that is meant to lock the thief out. The caller gets a fresh session.
 */
@Service
public class ChangePasswordUseCase {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginUseCase loginUseCase;

    public ChangePasswordUseCase(UserRepository userRepository, RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder, LoginUseCase loginUseCase) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.loginUseCase = loginUseCase;
    }

    @Transactional
    public AuthResult change(UUID userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .filter(User::isActive)
                .orElseThrow(() -> new UserNotFoundException(userId));
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new WrongPasswordException();
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        // Deleted rather than revoked: a revoked token that comes back looks stolen, and that would end
        // the session started below as well.
        refreshTokenRepository.deleteAllForUser(userId);
        return loginUseCase.issueTokens(user, null);
    }
}
