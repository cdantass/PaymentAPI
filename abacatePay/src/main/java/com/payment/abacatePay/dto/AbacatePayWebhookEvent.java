package com.payment.abacatePay.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AbacatePayWebhookEvent(

        String id,
        String event,
        Integer apiVersion,
        Boolean devMode,
        Data data

) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Data(
            Transparent transparent,
            String reason
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Transparent(
            String id,
            String externalId,
            Integer amount,
            Integer paidAmount,
            String status,
            String updatedAt
    ) {
    }
}
