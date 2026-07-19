CREATE TABLE IF NOT EXISTS plugin_demo_heartbeat (
    id UUID PRIMARY KEY,
    message VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO plugin_demo_heartbeat(id, message)
VALUES ('0190f6c4-6200-7000-8000-000000000501', 'Somirk demo plugin migration applied')
ON CONFLICT (id) DO NOTHING;
