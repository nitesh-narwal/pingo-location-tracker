package me.niteshh.locationtracker.identity.application;

import me.niteshh.locationtracker.identity.UserRegistered;
import me.niteshh.locationtracker.identity.domain.User;
import me.niteshh.locationtracker.identity.infrastructure.UserRepository;
import me.niteshh.locationtracker.shared.config.PingoProperties;
import me.niteshh.locationtracker.shared.exception.DuplicateEmailException;
import me.niteshh.locationtracker.shared.exception.RegistrationClosedException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegisterUseCase {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;
    private final PingoProperties properties;

    public RegisterUseCase(UserRepository userRepository, PasswordEncoder passwordEncoder,
            ApplicationEventPublisher events, PingoProperties properties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.events = events;
        this.properties = properties;
    }

    @Transactional
    public User register(String email, String rawPassword, String fullName) {
        if (!properties.getRegistration().isOpen()) {
            throw new RegistrationClosedException();
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateEmailException(email);
        }
        User user = new User(email.toLowerCase(), passwordEncoder.encode(rawPassword), fullName);
        User saved = userRepository.save(user);
        events.publishEvent(new UserRegistered(saved.getId(), saved.getEmail()));
        return saved;
    }
}
