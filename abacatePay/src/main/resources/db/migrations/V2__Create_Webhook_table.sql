CREATE TABLE webhook_events (
    id           VARCHAR(100) PRIMARY KEY,    -- id do evento da AbacatePay (log_...)
    event_type   VARCHAR(60)  NOT NULL,
    payment_id   BIGINT REFERENCES payments(id),
    payload      JSONB        NOT NULL,
    received_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);