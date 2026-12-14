package me.niteshh.locationtracker.reminder.application;

import java.util.UUID;
import me.niteshh.locationtracker.reminder.domain.ReminderItem;
import me.niteshh.locationtracker.reminder.infrastructure.ReminderItemRepository;
import me.niteshh.locationtracker.shared.exception.ReminderItemNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateItemUseCase {

    private final ReminderItemRepository reminderItemRepository;

    public UpdateItemUseCase(ReminderItemRepository reminderItemRepository) {
        this.reminderItemRepository = reminderItemRepository;
    }

    @Transactional
    public ReminderItem update(UUID userId, UUID reminderId, UUID itemId, String content, Boolean done) {
        ReminderItem item = reminderItemRepository.findByIdAndReminderId(itemId, reminderId)
                .filter(i -> i.getReminder().getUserId().equals(userId))
                .orElseThrow(() -> new ReminderItemNotFoundException(itemId));
        if (content != null) {
            item.setContent(content);
        }
        if (done != null) {
            item.setDone(done);
        }
        return item;
    }
}
