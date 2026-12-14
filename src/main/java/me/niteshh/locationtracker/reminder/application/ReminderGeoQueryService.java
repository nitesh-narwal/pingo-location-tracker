package me.niteshh.locationtracker.reminder.application;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import me.niteshh.locationtracker.reminder.api.ReminderGeoQueryPort;
import me.niteshh.locationtracker.reminder.api.ReminderGeoView;
import me.niteshh.locationtracker.reminder.domain.Reminder;
import me.niteshh.locationtracker.reminder.domain.ReminderItem;
import me.niteshh.locationtracker.reminder.infrastructure.ReminderGeoRow;
import me.niteshh.locationtracker.reminder.infrastructure.ReminderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(propagation = Propagation.MANDATORY)
public class ReminderGeoQueryService implements ReminderGeoQueryPort {

    private final ReminderRepository reminderRepository;

    public ReminderGeoQueryService(ReminderRepository reminderRepository) {
        this.reminderRepository = reminderRepository;
    }

    @Override
    public List<ReminderGeoView> evaluatePosition(UUID userId, double latitude, double longitude,
            LocalDateTime localTime) {
        Map<UUID, Double> distances = reminderRepository.lockEnabledWithDistance(userId, latitude, longitude)
                .stream()
                .collect(Collectors.toMap(ReminderGeoRow::getId, ReminderGeoRow::getDistanceMeters));

        List<ReminderGeoView> alerts = new ArrayList<>();
        for (Reminder reminder : reminderRepository.findAllById(distances.keySet())) {
            double distance = distances.get(reminder.getId());
            if (reminder.observe(distance, localTime, Instant.now())) {
                List<String> openItems = reminder.getItems().stream()
                        .filter(item -> !item.isDone())
                        .map(ReminderItem::getContent)
                        .toList();
                alerts.add(new ReminderGeoView(reminder.getId(), reminder.getTitle(), openItems,
                        reminder.getRadiusMeters(), distance, reminder.getTriggerOn().name(), reminder.getArmedAt(),
                        reminder.isAlarm()));
            }
        }
        return alerts;
    }

    @Override
    public void markAlerted(UUID reminderId) {
        reminderRepository.findById(reminderId).ifPresent(Reminder::markAlerted);
    }
}
