-- Schema required by Spring Modulith's JPA event publication registry
-- (org.springframework.modulith:spring-modulith-starter-jpa), used to durably
-- record ReminderCreated / GeofenceEntered / etc. until every @ApplicationModuleListener
-- has completed -- this is what makes the internal event bus crash-safe.

CREATE TABLE event_publication (
    id                 UUID PRIMARY KEY,
    listener_id        VARCHAR(512) NOT NULL,
    event_type         VARCHAR(512) NOT NULL,
    serialized_event   TEXT NOT NULL,
    publication_date   TIMESTAMPTZ NOT NULL,
    completion_date    TIMESTAMPTZ
);

CREATE INDEX idx_event_publication_incomplete
    ON event_publication (completion_date)
    WHERE completion_date IS NULL;
