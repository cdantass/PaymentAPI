package com.payment.abacatePay.service;

import com.payment.abacatePay.entity.Payment;
import com.payment.abacatePay.entity.enums.PaymentStatus;
import com.payment.abacatePay.exception.InvalidWebhookPayloadException;
import com.payment.abacatePay.repository.PaymentRepository;
import com.payment.abacatePay.repository.WebhookEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class WebhookServiceTest {

    private PaymentRepository repository;
    private WebhookEventRepository events;
    private WebhookService service;

    @BeforeEach
    void setUp() {
        repository = mock(PaymentRepository.class);
        events = mock(WebhookEventRepository.class);
        service = new WebhookService(repository, events);
    }

    private String body(String event, String id) {
        return """
                {"id":"log_1","event":"%s","apiVersion":2,"devMode":true,
                 "data":{"transparent":{"id":"%s","status":"PAID",
                 "updatedAt":"2026-12-01T10:00:00.000Z"},"extra":{}}}
                """.formatted(event, id);
    }

    private Payment payment(PaymentStatus status) {
        Payment p = new Payment();
        p.setStatus(status);
        p.setAbacatePayId("pix_1");
        return p;
    }

    @Test
    void completedMudaPendingParaPaid() {
        Payment p = payment(PaymentStatus.PENDING);
        when(repository.findByAbacatePayId("pix_1"))
                .thenReturn(Optional.of(p));

        service.process(body("transparent.completed", "pix_1"));

        assertEquals(PaymentStatus.PAID, p.getStatus());
        assertNotNull(p.getPaidAt());
        verify(repository).save(p);
        verify(events).save(any());
    }

    @Test
    void eventoComMesmoIdJaProcessadoEhIgnorado() {
        when(events.existsById("log_1")).thenReturn(true);

        service.process(body("transparent.completed", "pix_1"));

        verifyNoInteractions(repository);
        verify(events, never()).save(any());
    }

    @Test
    void eventoDuplicadoEhIdempotente() {
        Payment p = payment(PaymentStatus.PAID);
        when(repository.findByAbacatePayId("pix_1"))
                .thenReturn(Optional.of(p));

        service.process(body("transparent.completed", "pix_1"));

        verify(repository, never()).save(any());
    }

    @Test
    void refundedNaoEhRevertidoPorCompletedAtrasado() {
        Payment p = payment(PaymentStatus.REFUNDED);
        when(repository.findByAbacatePayId("pix_1"))
                .thenReturn(Optional.of(p));

        service.process(body("transparent.completed", "pix_1"));

        assertEquals(PaymentStatus.REFUNDED, p.getStatus());
        verify(repository, never()).save(any());
    }

    @Test
    void paidParaRefunded() {
        Payment p = payment(PaymentStatus.PAID);
        when(repository.findByAbacatePayId("pix_1"))
                .thenReturn(Optional.of(p));

        service.process(body("transparent.refunded", "pix_1"));

        assertEquals(PaymentStatus.REFUNDED, p.getStatus());
    }

    @Test
    void cobrancaDesconhecidaNaoFalha() {
        when(repository.findByAbacatePayId("x"))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(() ->
                service.process(body("transparent.completed", "x")));
        verify(repository, never()).save(any());
    }

    @Test
    void eventoNaoSuportadoEhIgnorado() {
        service.process(body("checkout.completed", "pix_1"));

        verifyNoInteractions(repository);
    }

    @Test
    void jsonInvalidoLancaExcecao() {
        assertThrows(InvalidWebhookPayloadException.class, () ->
                service.process("{nao e json"));
    }
}