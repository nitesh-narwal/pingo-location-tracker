package me.niteshh.locationtracker.reminder.application;

import java.util.UUID;
import me.niteshh.locationtracker.reminder.ReminderToggled;
import me.niteshh.locationtracker.reminder.domain.Reminder;
import me.niteshh.locationtracker.reminder.infrastructure.ReminderRepository;
import me.niteshh.locationtracker.shared.exception.ReminderNotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ToggleReminderUseCase {

    private final ReminderRepository reminderRepository;
    private final ApplicationEventPublisher events;

    public ToggleReminderUseCase(ReminderRepository reminderRepository, ApplicationEventPublisher events) {
        this.reminderRepository = reminderRepository;
        this.events = events;
    }

    @Transactional
    public Reminder toggle(UUID userId, UUID reminderId) {
        Reminder reminder = reminderRepository.findByIdAndUserId(reminderId, userId)
                .orElseThrow(() -> new ReminderNotFoundException(reminderId));
        if (reminder.isEnabled()) {
            reminder.disable();
        } else {
            reminder.enable();
        }
        events.publishEvent(new ReminderToggled(reminderId, userId, reminder.isEnabled()));
        return reminder;
    }
}
