package com.payment.abacatePay.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payment.abacatePay.dto.AbacatePayWebhookEvent;
import com.payment.abacatePay.entity.Payment;
import com.payment.abacatePay.entity.WebhookEvent;
import com.payment.abacatePay.entity.enums.PaymentStatus;
import com.payment.abacatePay.exception.InvalidWebhookPayloadException;
import com.payment.abacatePay.repository.PaymentRepository;
import com.payment.abacatePay.repository.WebhookEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Optional;

@Service
public class WebhookService {

    private static final Logger log =
            LoggerFactory.getLogger(WebhookService.class);

    // ObjectMapper próprio (Jackson 2): o Spring Boot 4 auto-configura
    // Jackson 3 por padrão, então não dependemos de um bean injetado.
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final PaymentRepository paymentRepository;
    private final WebhookEventRepository webhookEventRepository;

    public WebhookService(
            PaymentRepository paymentRepository,
            WebhookEventRepository webhookEventRepository
    ) {
        this.paymentRepository = paymentRepository;
        this.webhookEventRepository = webhookEventRepository;
    }

    @Transactional
    public void process(String rawBody) {
        AbacatePayWebhookEvent event = parse(rawBody);

        if (event.id() != null
                && webhookEventRepository.existsById(event.id())) {
            log.info(
                    "Webhook já processado, ignorando. eventId={}",
                    event.id()
            );
            return;
        }

        Long paymentId = apply(event);

        if (event.id() != null) {
            webhookEventRepository.save(
                    new WebhookEvent(
                            event.id(),
                            event.event(),
                            paymentId,
                            rawBody
                    )
            );
        }
    }

    /** Aplica o evento ao pagamento e devolve o id do pagamento (ou null). */
    private Long apply(AbacatePayWebhookEvent event) {
        Optional<PaymentStatus> target = targetStatus(event.event());

        if (target.isEmpty()) {
            log.info(
                    "Evento de webhook ignorado. eventId={}, event={}",
                    event.id(),
                    event.event()
            );
            return null;
        }

        if (event.data() == null
                || event.data().transparent() == null
                || event.data().transparent().id() == null) {
            throw new InvalidWebhookPayloadException(
                    "O evento não contém data.transparent.id"
            );
        }

        AbacatePayWebhookEvent.Transparent charge =
                event.data().transparent();

        Optional<Payment> found =
                paymentRepository.findByAbacatePayId(charge.id());

        if (found.isEmpty()) {
            // Cobrança desconhecida (outra origem ou criada fora desta API).
            // Responde 2xx para não gerar retentativas inúteis.
            log.warn(
                    "Webhook para cobrança desconhecida. "
                            + "eventId={}, abacatePayId={}",
                    event.id(),
                    charge.id()
            );
            return null;
        }

        Payment payment = found.get();
        PaymentStatus newStatus = target.get();

        if (payment.getStatus() == newStatus) {
            log.info(
                    "Webhook duplicado, status já aplicado. "
                            + "paymentId={}, status={}",
                    payment.getId(),
                    newStatus
            );
            return payment.getId();
        }

        if (!isAllowedTransition(payment.getStatus(), newStatus)) {
            log.warn(
                    "Transição de status ignorada. paymentId={}, "
                            + "de={}, para={}, eventId={}",
                    payment.getId(),
                    payment.getStatus(),
                    newStatus,
                    event.id()
            );
            return payment.getId();
        }

        payment.setStatus(newStatus);
        OffsetDateTime changedAt = parseTimestamp(charge.updatedAt());
        payment.setUpdatedAt(changedAt);

        if (newStatus == PaymentStatus.PAID
                && payment.getPaidAt() == null) {
            payment.setPaidAt(changedAt);
        }

        paymentRepository.save(payment);

        log.info(
                "Status do pagamento atualizado por webhook. "
                        + "paymentId={}, externalId={}, status={}, eventId={}",
                payment.getId(),
                payment.getExternalId(),
                newStatus,
                event.id()
        );

        return payment.getId();
    }

    private AbacatePayWebhookEvent parse(String rawBody) {
        try {
            AbacatePayWebhookEvent event =
                    OBJECT_MAPPER.readValue(
                            rawBody,
                            AbacatePayWebhookEvent.class
                    );

            if (event == null || event.event() == null) {
                throw new InvalidWebhookPayloadException(
                        "O evento não contém o campo 'event'"
                );
            }

            return event;

        } catch (JsonProcessingException exception) {
            throw new InvalidWebhookPayloadException(
                    "Corpo do webhook inválido", exception
            );
        }
    }

    private OffsetDateTime parseTimestamp(String value) {
        if (value == null || value.isBlank()) {
            return OffsetDateTime.now();
        }

        try {
            return OffsetDateTime.parse(value);
        } catch (DateTimeParseException exception) {
            return OffsetDateTime.now();
        }
    }

    private Optional<PaymentStatus> targetStatus(String event) {
        return switch (event) {
            case "transparent.completed" ->
                    Optional.of(PaymentStatus.PAID);
            case "transparent.refunded" ->
                    Optional.of(PaymentStatus.REFUNDED);
            case "transparent.disputed" ->
                    Optional.of(PaymentStatus.UNDER_DISPUTE);
            default -> Optional.empty();
        };
    }

    /**
     * PENDING/EXPIRED -> PAID; PAID -> REFUNDED/UNDER_DISPUTE;
     * UNDER_DISPUTE -> PAID/REFUNDED (disputa ganha/perdida).
     * REFUNDED é final: um evento atrasado não o reverte.
     */
    private boolean isAllowedTransition(
            PaymentStatus from,
            PaymentStatus to
    ) {
        return switch (from) {
            case PENDING, EXPIRED -> to == PaymentStatus.PAID;
            case PAID -> to == PaymentStatus.REFUNDED
                    || to == PaymentStatus.UNDER_DISPUTE;
            case UNDER_DISPUTE -> to == PaymentStatus.PAID
                    || to == PaymentStatus.REFUNDED;
            case REFUNDED -> false;
        };
    }
}