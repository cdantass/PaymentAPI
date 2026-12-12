CREATE TABLE payments (
    id               BIGSERIAL    PRIMARY KEY,
    external_id      VARCHAR(255) NOT NULL,
    abacatepay_id    VARCHAR(255) NOT NULL,
    amount           INTEGER      NOT NULL,
    description      VARCHAR(140) NOT NULL,
    br_code          TEXT         NOT NULL,
    br_code_base64   TEXT         NOT NULL,
    status           VARCHAR(30)  NOT NULL,
    development_mode BOOLEAN      NOT NULL,
    platform_fee     INTEGER,
    created_at       TIMESTAMPTZ  NOT NULL,
    updated_at       TIMESTAMPTZ,
    expires_at       TIMESTAMPTZ  NOT NULL,
    paid_at          TIMESTAMPTZ,
    CONSTRAINT uk_payment_external_id   UNIQUE (external_id),
    CONSTRAINT uk_payment_abacatepay_id UNIQUE (abacatepay_id),
    CONSTRAINT ck_payment_status CHECK (
        status IN ('PENDING', 'PAID', 'EXPIRED', 'REFUNDED', 'UNDER_DISPUTE')
    )
);

CREATE INDEX idx_payments_status_expires ON payments (status, expires_at);