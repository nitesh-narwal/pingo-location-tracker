package me.niteshh.locationtracker.identity.infrastructure;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import me.niteshh.locationtracker.identity.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    /** Native query bypasses the @SQLRestriction so already-soft-deleted rows are reachable (Section 5.2 purge job). */
    @Modifying
    @Query(value = "DELETE FROM users WHERE deleted_at IS NOT NULL AND deleted_at < :cutoff", nativeQuery = true)
    int purgeDeletedBefore(@Param("cutoff") Instant cutoff);

    /** Hard delete; the database cascades to everything the user owns. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "DELETE FROM users WHERE id = :id", nativeQuery = true)
    int eraseById(@Param("id") UUID id);
}
