package me.niteshh.locationtracker.reminder.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import me.niteshh.locationtracker.reminder.domain.Reminder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReminderRepository extends JpaRepository<Reminder, UUID> {

    Optional<Reminder> findByIdAndUserId(UUID id, UUID userId);

    Page<Reminder> findByUserId(UUID userId, Pageable pageable);

    Page<Reminder> findByUserIdAndEnabled(UUID userId, boolean enabled, Pageable pageable);

    /**
     * Distance to every enabled reminder (not just nearby ones: leaving has to be noticed too).
     * {@code FOR UPDATE} makes concurrent position reports for one user take turns.
     */
    @Query(value = """
            SELECT id AS id,
                   ST_Distance(location, ST_MakePoint(:lng, :lat)::geography) AS distanceMeters
            FROM reminders
            WHERE user_id = :userId
              AND is_enabled = TRUE
              AND deleted_at IS NULL
            FOR UPDATE
            """, nativeQuery = true)
    List<ReminderGeoRow> lockEnabledWithDistance(@Param("userId") UUID userId, @Param("lat") double lat, @Param("lng") double lng);

    /** Native query bypasses the @SQLRestriction so already-soft-deleted rows are reachable (Section 5.2 purge job). */
    @org.springframework.data.jpa.repository.Modifying
    @Query(value = "DELETE FROM reminders WHERE deleted_at IS NOT NULL AND deleted_at < :cutoff", nativeQuery = true)
    int purgeDeletedBefore(@Param("cutoff") java.time.Instant cutoff);
}
