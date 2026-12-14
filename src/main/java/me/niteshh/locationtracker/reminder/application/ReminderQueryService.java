package me.niteshh.locationtracker.reminder.application;

import java.util.Optional;
import java.util.UUID;
import me.niteshh.locationtracker.reminder.domain.Reminder;
import me.niteshh.locationtracker.reminder.infrastructure.ReminderRepository;
import me.niteshh.locationtracker.shared.exception.ReminderNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReminderQueryService {

    private final ReminderRepository reminderRepository;

    public ReminderQueryService(ReminderRepository reminderRepository) {
        this.reminderRepository = reminderRepository;
    }

    /** Per-user reminder list cached on read, evicted on any write (Section 5.2). */
    public Page<Reminder> list(UUID userId, Optional<Boolean> enabled, Pageable pageable) {
        return enabled.map(e -> reminderRepository.findByUserIdAndEnabled(userId, e, pageable))
                .orElseGet(() -> reminderRepository.findByUserId(userId, pageable));
    }

    public Reminder get(UUID userId, UUID reminderId) {
        return reminderRepository.findByIdAndUserId(reminderId, userId)
                .orElseThrow(() -> new ReminderNotFoundException(reminderId));
    }
}
