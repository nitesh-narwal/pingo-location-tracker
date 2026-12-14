package me.niteshh.locationtracker.reminder.infrastructure;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import me.niteshh.locationtracker.reminder.domain.ReminderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReminderItemRepository extends JpaRepository<ReminderItem, UUID> {
    Optional<ReminderItem> findByIdAndReminderId(UUID id, UUID reminderId);


    /** Must run before {@code ReminderRepository.purgeDeletedBefore} (FK to reminders). */
    @Modifying
    @Query(value = "DELETE FROM reminder_items WHERE deleted_at IS NOT NULL AND deleted_at < :cutoff", nativeQuery = true)
    int purgeDeletedBefore(@Param("cutoff") Instant cutoff);
}
