package me.niteshh.locationtracker.reminder.application;

import java.util.UUID;
import me.niteshh.locationtracker.reminder.ReminderDeleted;
import me.niteshh.locationtracker.reminder.domain.Reminder;
import me.niteshh.locationtracker.reminder.domain.ReminderItem;
import me.niteshh.locationtracker.reminder.infrastructure.ReminderRepository;
import me.niteshh.locationtracker.shared.exception.ReminderNotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeleteReminderUseCase {

    private final ReminderRepository reminderRepository;
    private final ApplicationEventPublisher events;

    public DeleteReminderUseCase(ReminderRepository reminderRepository, ApplicationEventPublisher events) {
        this.reminderRepository = reminderRepository;
        this.events = events;
    }

    /**
     * Soft delete only -- see Section 5.2; a scheduled job hard-purges past the
     * retention window. Items are cascade-marked deleted too: ReminderPurgeJob
     * purges reminder_items before reminders (FK), so any item left un-marked
     * here would still be "live" when the parent reminder row is later
     * hard-deleted, violating the reminder_items -> reminders foreign key.
     */
    @Transactional
    public void delete(UUID userId, UUID reminderId) {
        Reminder reminder = reminderRepository.findByIdAndUserId(reminderId, userId)
                .orElseThrow(() -> new ReminderNotFoundException(reminderId));
        reminder.getItems().forEach(ReminderItem::markDeleted);
        reminder.markDeleted();
        events.publishEvent(new ReminderDeleted(reminderId, userId));
    }
}
