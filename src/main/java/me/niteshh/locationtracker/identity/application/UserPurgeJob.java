package me.niteshh.locationtracker.identity.application;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import me.niteshh.locationtracker.identity.infrastructure.UserRepository;
import me.niteshh.locationtracker.shared.config.PingoProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Hard-purges soft-deleted users past the retention window -- Section 5.2. */
@Component
public class UserPurgeJob {

    private static final Logger log = LoggerFactory.getLogger(UserPurgeJob.class);

    private final UserRepository userRepository;
    private final PingoProperties properties;

    public UserPurgeJob(UserRepository userRepository, PingoProperties properties) {
        this.userRepository = userRepository;
        this.properties = properties;
    }

    @Scheduled(cron = "0 30 3 * * *") // daily at 03:30
    @Transactional
    public void purge() {
        Instant cutoff = Instant.now().minus(properties.getSoftDelete().getRetentionDays(), ChronoUnit.DAYS);
        int deleted = userRepository.purgeDeletedBefore(cutoff);
        if (deleted > 0) {
            log.info("Purged {} soft-deleted users older than {} days", deleted, properties.getSoftDelete().getRetentionDays());
        }
    }
}
