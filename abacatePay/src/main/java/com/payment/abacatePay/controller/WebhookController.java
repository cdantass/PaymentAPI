package com.payment.abacatePay.controller;

import com.payment.abacatePay.service.WebhookService;
import com.payment.abacatePay.webhook.WebhookSignatureValidator;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/webhooks")
public class WebhookController {

    private final WebhookSignatureValidator signatureValidator;
    private final WebhookService webhookService;

    public WebhookController(
            WebhookSignatureValidator signatureValidator,
            WebhookService webhookService
    ) {
        this.signatureValidator = signatureValidator;
        this.webhookService = webhookService;
    }

    /**
     * Recebe o corpo como bytes brutos: a assinatura HMAC é calculada
     * sobre o corpo exatamente como chegou, antes de qualquer parse.
     */
    @PostMapping("/abacatepay")
    public ResponseEntity<Void> receive(
            @RequestBody byte[] rawBody,
            @RequestHeader(value = "X-Webhook-Secret", required = false)
            String headerSecret,
            @RequestParam(value = "webhookSecret", required = false)
            String querySecret,
            @RequestHeader(value = "X-Webhook-Signature", required = false)
            String signature
    ) {
        String secret = headerSecret != null ? headerSecret : querySecret;

        signatureValidator.validate(secret, signature, rawBody);

        webhookService.process(
                new String(rawBody, StandardCharsets.UTF_8)
        );

        return ResponseEntity.ok().build();
    }
}
