package me.niteshh.locationtracker.identity.interfaces;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import me.niteshh.locationtracker.identity.application.AuthResult;
import me.niteshh.locationtracker.identity.application.LoginUseCase;
import me.niteshh.locationtracker.identity.application.LogoutUseCase;
import me.niteshh.locationtracker.identity.application.RefreshTokenUseCase;
import me.niteshh.locationtracker.identity.application.RegisterUseCase;
import me.niteshh.locationtracker.identity.domain.User;
import me.niteshh.locationtracker.identity.interfaces.dto.AuthResponse;
import me.niteshh.locationtracker.identity.interfaces.dto.LoginRequest;
import me.niteshh.locationtracker.identity.interfaces.dto.RegisterRequest;
import me.niteshh.locationtracker.identity.interfaces.dto.UserResponse;
import me.niteshh.locationtracker.shared.exception.InvalidRefreshTokenException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** See Section 10 (API Design) -- POST /register, /login, /refresh, /logout. */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final RegisterUseCase registerUseCase;
    private final LoginUseCase loginUseCase;
    private final RefreshTokenUseCase refreshTokenUseCase;
    private final LogoutUseCase logoutUseCase;
    private final RefreshCookieUtil cookies;

    public AuthController(RegisterUseCase registerUseCase, LoginUseCase loginUseCase,
            RefreshTokenUseCase refreshTokenUseCase, LogoutUseCase logoutUseCase, RefreshCookieUtil cookies) {
        this.registerUseCase = registerUseCase;
        this.loginUseCase = loginUseCase;
        this.refreshTokenUseCase = refreshTokenUseCase;
        this.logoutUseCase = logoutUseCase;
        this.cookies = cookies;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        User user = registerUseCase.register(request.email(), request.password(), request.fullName());
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(user));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResult result = loginUseCase.login(request.email(), request.password(), request.deviceId());
        return withAuthCookies(result);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(HttpServletRequest servletRequest) {
        if (!cookies.csrfValid(servletRequest)) {
            throw new InvalidRefreshTokenException();
        }
        String rawRefreshToken = cookies.readRefreshToken(servletRequest);
        AuthResult result = refreshTokenUseCase.refresh(rawRefreshToken);
        return withAuthCookies(result);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest servletRequest) {
        if (!cookies.csrfValid(servletRequest)) {
            throw new InvalidRefreshTokenException();
        }
        logoutUseCase.logout(cookies.readRefreshToken(servletRequest));
        return ResponseEntity.noContent().headers(cookies.clearedHeaders()).build();
    }

    private ResponseEntity<AuthResponse> withAuthCookies(AuthResult result) {
        return ResponseEntity.ok().headers(cookies.sessionHeaders(result)).body(AuthResponse.from(result));
    }
}
