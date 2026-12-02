package com.payment.abacatePay.exception;

public class InvalidWebhookPayloadException extends RuntimeException {

    public InvalidWebhookPayloadException(String message, Throwable cause) {
        super(message, cause);
    }

    public InvalidWebhookPayloadException(String message) {
        super(message);
    }
}
