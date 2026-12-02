CREATE TABLE webhook_events (
    id          VARCHAR(100) PRIMARY KEY,
    event_type  VARCHAR(60)  NOT NULL,
    payment_id  BIGINT       REFERENCES payments (id),
    payload     JSONB        NOT NULL,
    received_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_webhook_events_payment ON webhook_events (payment_id);