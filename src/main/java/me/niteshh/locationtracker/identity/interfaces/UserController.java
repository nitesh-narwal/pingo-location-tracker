package me.niteshh.locationtracker.identity.interfaces;

import jakarta.validation.Valid;
import me.niteshh.locationtracker.identity.application.AuthResult;
import me.niteshh.locationtracker.identity.application.ChangePasswordUseCase;
import me.niteshh.locationtracker.identity.application.DeleteAccountUseCase;
import me.niteshh.locationtracker.identity.domain.User;
import me.niteshh.locationtracker.identity.infrastructure.UserRepository;
import me.niteshh.locationtracker.identity.interfaces.dto.AuthResponse;
import me.niteshh.locationtracker.identity.interfaces.dto.ChangePasswordRequest;
import me.niteshh.locationtracker.identity.interfaces.dto.DeleteAccountRequest;
import me.niteshh.locationtracker.identity.interfaces.dto.UserResponse;
import me.niteshh.locationtracker.shared.exception.UserNotFoundException;
import me.niteshh.locationtracker.shared.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** See Section 10 -- GET /users/me, plus password change and account deletion. */
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserRepository userRepository;
    private final ChangePasswordUseCase changePasswordUseCase;
    private final DeleteAccountUseCase deleteAccountUseCase;
    private final RefreshCookieUtil cookies;

    public UserController(UserRepository userRepository, ChangePasswordUseCase changePasswordUseCase,
            DeleteAccountUseCase deleteAccountUseCase, RefreshCookieUtil cookies) {
        this.userRepository = userRepository;
        this.changePasswordUseCase = changePasswordUseCase;
        this.deleteAccountUseCase = deleteAccountUseCase;
        this.cookies = cookies;
    }

    @GetMapping("/me")
    public UserResponse me() {
        User user = userRepository.findById(CurrentUser.id())
                .orElseThrow(() -> new UserNotFoundException(CurrentUser.id()));
        return UserResponse.from(user);
    }

    /** Ends every other session and starts a new one for the caller. */
    @PutMapping("/me/password")
    public ResponseEntity<AuthResponse> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        AuthResult result = changePasswordUseCase.change(CurrentUser.id(), request.currentPassword(), request.newPassword());
        return ResponseEntity.ok().headers(cookies.sessionHeaders(result)).body(AuthResponse.from(result));
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteAccount(@Valid @RequestBody DeleteAccountRequest request) {
        deleteAccountUseCase.delete(CurrentUser.id(), request.password());
        return ResponseEntity.noContent().headers(cookies.clearedHeaders()).build();
    }
}
