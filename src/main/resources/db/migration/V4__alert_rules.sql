-- Arrive/leave reminders, one-time reminders, day/time windows, and the
-- observed inside/outside state that stops repeat alerts while staying put.
ALTER TABLE reminders ADD COLUMN trigger_on          VARCHAR(10) NOT NULL DEFAULT 'ARRIVE';
ALTER TABLE reminders ADD COLUMN one_time            BOOLEAN     NOT NULL DEFAULT FALSE;
ALTER TABLE reminders ADD COLUMN active_days         INTEGER     NOT NULL DEFAULT 127
    CHECK (active_days BETWEEN 1 AND 127);
ALTER TABLE reminders ADD COLUMN active_from_minute  INTEGER;
ALTER TABLE reminders ADD COLUMN active_until_minute INTEGER;
ALTER TABLE reminders ADD COLUMN inside              BOOLEAN;
ALTER TABLE reminders ADD COLUMN inside_seen_at      TIMESTAMPTZ;
ALTER TABLE reminders ADD COLUMN armed_at            TIMESTAMPTZ NOT NULL DEFAULT now();

ALTER TABLE reminders ADD CONSTRAINT reminders_time_window_check CHECK (
    (active_from_minute IS NULL AND active_until_minute IS NULL)
    OR (active_from_minute BETWEEN 0 AND 1439 AND active_until_minute BETWEEN 0 AND 1439));
