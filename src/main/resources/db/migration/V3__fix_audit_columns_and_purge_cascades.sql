-- ReminderItem extends Auditable, which maps created_by/updated_by. V1 never
-- created them, so Hibernate schema validation failed and the app could not boot.
ALTER TABLE reminder_items ADD COLUMN created_by UUID;
ALTER TABLE reminder_items ADD COLUMN updated_by UUID;

-- The nightly purge hard-deletes old reminders. Without cascades it hits a foreign
-- key violation as soon as a purged reminder has items or trigger history.
ALTER TABLE reminder_items
    DROP CONSTRAINT reminder_items_reminder_id_fkey,
    ADD CONSTRAINT reminder_items_reminder_id_fkey
        FOREIGN KEY (reminder_id) REFERENCES reminders(id) ON DELETE CASCADE;

ALTER TABLE reminder_triggers
    DROP CONSTRAINT reminder_triggers_reminder_id_fkey,
    ADD CONSTRAINT reminder_triggers_reminder_id_fkey
        FOREIGN KEY (reminder_id) REFERENCES reminders(id) ON DELETE CASCADE;

ALTER TABLE notification_deliveries
    DROP CONSTRAINT notification_deliveries_trigger_id_fkey,
    ADD CONSTRAINT notification_deliveries_trigger_id_fkey
        FOREIGN KEY (trigger_id) REFERENCES reminder_triggers(id) ON DELETE CASCADE;
