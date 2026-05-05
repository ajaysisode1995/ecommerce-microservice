-- V1__create_notifications_table.sql
CREATE TABLE IF NOT EXISTS notifications (
    id                UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id           VARCHAR(36) NOT NULL,
    channel           VARCHAR(20) NOT NULL,
    status            VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    subject           VARCHAR(500),
    body              TEXT,
    priority          VARCHAR(10) NOT NULL DEFAULT 'NORMAL',
    source_event_type VARCHAR(60),
    correlation_id    VARCHAR(100),
    failure_reason    VARCHAR(500),
    retry_count       INTEGER     NOT NULL DEFAULT 0,
    sent_at           TIMESTAMPTZ,
    read_at           TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_notif_channel  CHECK (channel  IN ('EMAIL','SMS','PUSH','IN_APP')),
    CONSTRAINT chk_notif_status   CHECK (status   IN ('PENDING','SENT','FAILED','READ')),
    CONSTRAINT chk_notif_priority CHECK (priority IN ('HIGH','NORMAL','LOW'))
);

CREATE INDEX IF NOT EXISTS idx_notif_user_id   ON notifications(user_id);
CREATE INDEX IF NOT EXISTS idx_notif_status    ON notifications(status);
CREATE INDEX IF NOT EXISTS idx_notif_channel   ON notifications(channel);
CREATE INDEX IF NOT EXISTS idx_notif_created   ON notifications(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_notif_user_unread ON notifications(user_id, status)
    WHERE status IN ('PENDING','SENT');

COMMENT ON TABLE notifications IS 'Persisted notification records for all channels';