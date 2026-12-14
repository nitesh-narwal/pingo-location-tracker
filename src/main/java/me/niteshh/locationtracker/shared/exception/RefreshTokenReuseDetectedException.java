package me.niteshh.locationtracker.shared.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when an already-rotated (revoked) refresh token is presented again --
 * a strong signal of token theft. The entire token family is revoked and the
 * caller is forced to re-authenticate. See Section 7 ("Rotation & reuse
 * detection").
 */
public class RefreshTokenReuseDetectedException extends DomainException {

    public RefreshTokenReuseDetectedException() {
        super("Refresh token reuse detected; all sessions for this token family have been revoked");
    }

    @Override
    public String errorCode() {
        return "REFRESH_TOKEN_REUSE_DETECTED";
    }

    @Override
    public HttpStatus status() {
        return HttpStatus.UNAUTHORIZED;
    }
}
