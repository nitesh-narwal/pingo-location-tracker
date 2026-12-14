package me.niteshh.locationtracker.reminder.application;

import java.util.UUID;
import me.niteshh.locationtracker.reminder.ReminderUpdated;
import me.niteshh.locationtracker.reminder.domain.Reminder;
import me.niteshh.locationtracker.reminder.infrastructure.ReminderRepository;
import me.niteshh.locationtracker.shared.exception.ReminderNotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateReminderUseCase {

    private final ReminderRepository reminderRepository;
    private final ApplicationEventPublisher events;

    public UpdateReminderUseCase(ReminderRepository reminderRepository, ApplicationEventPublisher events) {
        this.reminderRepository = reminderRepository;
        this.events = events;
    }

    @Transactional
    public Reminder update(UUID userId, UUID reminderId, UpdateReminderCommand command) {
        Reminder reminder = reminderRepository.findByIdAndUserId(reminderId, userId)
                .orElseThrow(() -> new ReminderNotFoundException(reminderId));

        reminder.setTitle(command.title());
        reminder.setNotes(command.notes());
        reminder.reconfigure(command.latitude(), command.longitude(), command.radiusMeters(), command.alertRule());
        reminder.setAddressLabel(command.addressLabel());
        reminder.setAlarm(command.alarm());
        reminder.setQuiet(command.quiet());

        events.publishEvent(new ReminderUpdated(reminderId, userId));
        return reminder;
    }
}
