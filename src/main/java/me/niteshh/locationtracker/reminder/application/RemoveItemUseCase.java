package me.niteshh.locationtracker.reminder.application;

import java.util.UUID;
import me.niteshh.locationtracker.reminder.domain.ReminderItem;
import me.niteshh.locationtracker.reminder.infrastructure.ReminderItemRepository;
import me.niteshh.locationtracker.shared.exception.ReminderItemNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RemoveItemUseCase {

    private final ReminderItemRepository reminderItemRepository;

    public RemoveItemUseCase(ReminderItemRepository reminderItemRepository) {
        this.reminderItemRepository = reminderItemRepository;
    }

    @Transactional
    public void remove(UUID userId, UUID reminderId, UUID itemId) {
        ReminderItem item = reminderItemRepository.findByIdAndReminderId(itemId, reminderId)
                .filter(i -> i.getReminder().getUserId().equals(userId))
                .orElseThrow(() -> new ReminderItemNotFoundException(itemId));
        item.markDeleted();
    }
}
