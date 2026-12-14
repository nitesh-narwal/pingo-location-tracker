package me.niteshh.locationtracker.reminder.application;

import java.util.UUID;
import me.niteshh.locationtracker.reminder.domain.Reminder;
import me.niteshh.locationtracker.reminder.domain.ReminderItem;
import me.niteshh.locationtracker.reminder.infrastructure.ReminderRepository;
import me.niteshh.locationtracker.shared.exception.ReminderNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AddItemUseCase {

    private final ReminderRepository reminderRepository;

    public AddItemUseCase(ReminderRepository reminderRepository) {
        this.reminderRepository = reminderRepository;
    }

    @Transactional
    public ReminderItem addItem(UUID userId, UUID reminderId, String content) {
        Reminder reminder = reminderRepository.findByIdAndUserId(reminderId, userId)
                .orElseThrow(() -> new ReminderNotFoundException(reminderId));
        return reminder.addItem(content);
    }
}
