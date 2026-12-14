package me.niteshh.locationtracker.identity.domain;

/**
 * MVP ships a single USER role; ADMIN is reserved from day one (present in
 * the JWT {@code roles} claim shape) so an admin/support role can be added
 * later without a token-format migration. See Section 7.
 */
public enum Role {
    USER,
    ADMIN
}
