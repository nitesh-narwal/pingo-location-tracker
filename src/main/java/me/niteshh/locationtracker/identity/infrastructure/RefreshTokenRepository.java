package me.niteshh.locationtracker.identity.infrastructure;

import java.util.Optional;
import java.util.UUID;
import me.niteshh.locationtracker.identity.domain.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("update RefreshToken t set t.revokedAt = CURRENT_TIMESTAMP where t.userId = :userId and t.revokedAt is null")
    void revokeAllActiveForUser(@Param("userId") UUID userId);

    /** Removes the sessions outright, so an old token is simply unknown: replaying one is not "reuse". */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from RefreshToken t where t.userId = :userId")
    void deleteAllForUser(@Param("userId") UUID userId);

    @Modifying
    @Query("delete from RefreshToken t where t.expiresAt < CURRENT_TIMESTAMP")
    int deleteAllExpired();
}
