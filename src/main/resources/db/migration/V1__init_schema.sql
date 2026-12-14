-- Pingo initial schema (see pingo-architecture.md Section 6)

CREATE EXTENSION IF NOT EXISTS postgis;
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ============================================================= users
CREATE TABLE users (
    id                 UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    email              VARCHAR(255) NOT NULL UNIQUE,
    password_hash      VARCHAR(255) NOT NULL,
    full_name          VARCHAR(255) NOT NULL,
    role               VARCHAR(20)  NOT NULL DEFAULT 'USER',
    is_email_verified  BOOLEAN NOT NULL DEFAULT FALSE,
    is_active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at         TIMESTAMPTZ NULL,
    created_by         UUID,
    updated_by         UUID
);

-- ============================================================= devices
CREATE TABLE devices (
    id             UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id        UUID NOT NULL REFERENCES users(id),
    platform       VARCHAR(20) NOT NULL, -- web | android | ios
    push_token     VARCHAR(1000) NOT NULL,
    push_provider  VARCHAR(20) NOT NULL, -- web_push | fcm
    last_seen_at   TIMESTAMPTZ,
    is_active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_devices_user_active ON devices (user_id, is_active);

-- ============================================================= refresh_tokens
CREATE TABLE refresh_tokens (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id         UUID NOT NULL REFERENCES users(id),
    device_id       UUID REFERENCES devices(id),
    token_hash      VARCHAR(255) NOT NULL UNIQUE,
    replaced_by_id  UUID REFERENCES refresh_tokens(id),
    issued_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at      TIMESTAMPTZ NOT NULL,
    revoked_at      TIMESTAMPTZ NULL
);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);

-- ============================================================= reminders
CREATE TABLE reminders (
    id             UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id        UUID NOT NULL REFERENCES users(id),
    title          VARCHAR(200) NOT NULL,
    notes          TEXT,
    latitude       DOUBLE PRECISION NOT NULL,
    longitude      DOUBLE PRECISION NOT NULL,
    location       GEOGRAPHY(Point, 4326) NOT NULL,
    radius_meters  INTEGER NOT NULL CHECK (radius_meters BETWEEN 50 AND 5000),
    is_enabled     BOOLEAN NOT NULL DEFAULT TRUE,
    address_label  VARCHAR(500),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at     TIMESTAMPTZ NULL,
    created_by     UUID,
    updated_by     UUID
);

CREATE INDEX idx_reminders_location ON reminders USING GIST (location);
CREATE INDEX idx_reminders_user_enabled ON reminders (user_id, is_enabled) WHERE deleted_at IS NULL;

-- ============================================================= reminder_items
CREATE TABLE reminder_items (
    id            UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    reminder_id   UUID NOT NULL REFERENCES reminders(id),
    content       VARCHAR(500) NOT NULL,
    is_done       BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order    INTEGER NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at    TIMESTAMPTZ NULL
);

CREATE INDEX idx_reminder_items_reminder ON reminder_items (reminder_id) WHERE deleted_at IS NULL;

-- ============================================================= reminder_triggers
CREATE TABLE reminder_triggers (
    id               UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    reminder_id      UUID NOT NULL REFERENCES reminders(id),
    user_id          UUID NOT NULL REFERENCES users(id),
    dedup_key        VARCHAR(150) NOT NULL UNIQUE,
    distance_meters  DOUBLE PRECISION NOT NULL,
    status           VARCHAR(20) NOT NULL DEFAULT 'pending', -- pending|sent|failed|suppressed
    triggered_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_reminder_triggers_reminder ON reminder_triggers (reminder_id);
CREATE INDEX idx_reminder_triggers_user ON reminder_triggers (user_id);

-- ============================================================= notification_deliveries
CREATE TABLE notification_deliveries (
    id             UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    trigger_id     UUID NOT NULL REFERENCES reminder_triggers(id),
    device_id      UUID NOT NULL REFERENCES devices(id),
    channel        VARCHAR(20) NOT NULL, -- web_push|fcm
    status         VARCHAR(20) NOT NULL,
    sent_at        TIMESTAMPTZ,
    delivered_at   TIMESTAMPTZ,
    error_message  TEXT
);

CREATE INDEX idx_notification_deliveries_trigger ON notification_deliveries (trigger_id);
