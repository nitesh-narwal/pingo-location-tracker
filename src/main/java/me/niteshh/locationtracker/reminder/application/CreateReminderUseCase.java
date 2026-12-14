package me.niteshh.locationtracker.reminder.application;

import me.niteshh.locationtracker.reminder.ReminderCreated;
import me.niteshh.locationtracker.reminder.domain.Reminder;
import me.niteshh.locationtracker.reminder.infrastructure.ReminderRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** See Section 10 sequence diagram "Create Reminder". */
@Service
public class CreateReminderUseCase {

    private final ReminderRepository reminderRepository;
    private final ApplicationEventPublisher events;

    public CreateReminderUseCase(ReminderRepository reminderRepository, ApplicationEventPublisher events) {
        this.reminderRepository = reminderRepository;
        this.events = events;
    }

    @Transactional
    public Reminder create(java.util.UUID userId, CreateReminderCommand command) {
        Reminder reminder = new Reminder(userId, command.title(), command.notes(), command.latitude(),
                command.longitude(), command.radiusMeters(), command.addressLabel());
        reminder.applyRule(command.alertRule());
        reminder.setAlarm(command.alarm());
        reminder.setQuiet(command.quiet());
        if (command.items() != null) {
            command.items().forEach(reminder::addItem);
        }
        Reminder saved = reminderRepository.save(reminder);
        events.publishEvent(new ReminderCreated(saved.getId(), userId));
        return saved;
    }
}
