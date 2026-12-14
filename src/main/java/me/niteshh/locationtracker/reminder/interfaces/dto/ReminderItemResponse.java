package me.niteshh.locationtracker.reminder.interfaces.dto;

import java.util.UUID;
import me.niteshh.locationtracker.reminder.domain.ReminderItem;

public record ReminderItemResponse(UUID id, String content, boolean done, int sortOrder) {
    public static ReminderItemResponse from(ReminderItem item) {
        return new ReminderItemResponse(item.getId(), item.getContent(), item.isDone(), item.getSortOrder());
    }
}
