package com.payment.abacatePay.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;

@Entity
@Table(name = "webhook_events")
public class WebhookEvent {

    @Id
    @Column(length = 100)
    private String id;

    @Column(name = "event_type", nullable = false, length = 60)
    private String eventType;

    @Column(name = "payment_id")
    private Long paymentId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private String payload;

    @Column(name = "received_at", nullable = false)
    private OffsetDateTime receivedAt;

    public WebhookEvent() {
    }

    public WebhookEvent(
            String id,
            String eventType,
            Long paymentId,
            String payload
    ) {
        this.id = id;
        this.eventType = eventType;
        this.paymentId = paymentId;
        this.payload = payload;
        this.receivedAt = OffsetDateTime.now();
    }

    public String getId() {
        return id;
    }

    public String getEventType() {
        return eventType;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public String getPayload() {
        return payload;
    }

    public OffsetDateTime getReceivedAt() {
        return receivedAt;
    }
}