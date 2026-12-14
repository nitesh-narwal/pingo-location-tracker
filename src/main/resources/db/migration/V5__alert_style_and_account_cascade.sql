-- How a reminder alerts: ring like an alarm until dismissed, and/or switch the phone to
-- vibrate while the user is at the place (the Android app does the latter).
ALTER TABLE reminders ADD COLUMN alarm BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE reminders ADD COLUMN quiet BOOLEAN NOT NULL DEFAULT FALSE;

-- Deleting an account removes everything it owns in one statement. Without these cascades the
-- delete (and the nightly purge of soft-deleted users) fails on the first foreign key.
ALTER TABLE devices
    DROP CONSTRAINT devices_user_id_fkey,
    ADD CONSTRAINT devices_user_id_fkey FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;

ALTER TABLE refresh_tokens
    DROP CONSTRAINT refresh_tokens_user_id_fkey,
    ADD CONSTRAINT refresh_tokens_user_id_fkey FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;

ALTER TABLE reminders
    DROP CONSTRAINT reminders_user_id_fkey,
    ADD CONSTRAINT reminders_user_id_fkey FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;

ALTER TABLE reminder_triggers
    DROP CONSTRAINT reminder_triggers_user_id_fkey,
    ADD CONSTRAINT reminder_triggers_user_id_fkey FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;
