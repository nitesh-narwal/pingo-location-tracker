package me.niteshh.locationtracker.identity.application;

import java.util.UUID;
import me.niteshh.locationtracker.identity.domain.User;
import me.niteshh.locationtracker.identity.infrastructure.UserRepository;
import me.niteshh.locationtracker.shared.exception.UserNotFoundException;
import me.niteshh.locationtracker.shared.exception.WrongPasswordException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Erases the account and everything it owns (reminders, history, devices, sessions) for good. */
@Service
public class DeleteAccountUseCase {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DeleteAccountUseCase(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void delete(UUID userId, String password) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new WrongPasswordException();
        }
        // The rows that belong to the user go with it: see the ON DELETE CASCADE keys in V3 and V5.
        userRepository.eraseById(userId);
    }
}
