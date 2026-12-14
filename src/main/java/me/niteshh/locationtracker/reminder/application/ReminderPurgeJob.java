package me.niteshh.locationtracker.reminder.application;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import me.niteshh.locationtracker.reminder.infrastructure.ReminderItemRepository;
import me.niteshh.locationtracker.reminder.infrastructure.ReminderRepository;
import me.niteshh.locationtracker.shared.config.PingoProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Hard-purges soft-deleted reminders/items past the retention window -- Section 5.2. */
@Component
public class ReminderPurgeJob {

    private static final Logger log = LoggerFactory.getLogger(ReminderPurgeJob.class);

    private final ReminderRepository reminderRepository;
    private final ReminderItemRepository reminderItemRepository;
    private final PingoProperties properties;

    public ReminderPurgeJob(ReminderRepository reminderRepository, ReminderItemRepository reminderItemRepository,
            PingoProperties properties) {
        this.reminderRepository = reminderRepository;
        this.reminderItemRepository = reminderItemRepository;
        this.properties = properties;
    }

    @Scheduled(cron = "0 0 4 * * *") // daily at 04:00
    @Transactional
    public void purge() {
        Instant cutoff = Instant.now().minus(properties.getSoftDelete().getRetentionDays(), ChronoUnit.DAYS);
        int items = reminderItemRepository.purgeDeletedBefore(cutoff); // items first: FK to reminders
        int reminders = reminderRepository.purgeDeletedBefore(cutoff);
        if (items > 0 || reminders > 0) {
            log.info("Purged {} reminder_items and {} reminders older than {} days",
                    items, reminders, properties.getSoftDelete().getRetentionDays());
        }
    }
}
