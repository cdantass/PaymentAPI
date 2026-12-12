package com.payment.abacatePay.webhook;

import com.payment.abacatePay.exception.WebhookAuthenticationException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class WebhookSignatureValidatorTest {

    private final WebhookSignatureValidator validator =
            new WebhookSignatureValidator("meu-segredo", "chave-publica");

    private final byte[] body =
            "{\"event\":\"transparent.completed\"}"
                    .getBytes(StandardCharsets.UTF_8);

    @Test
    void aceitaSegredoEAssinaturaValidos() {
        String signature = validator.computeSignature(body);

        assertDoesNotThrow(() ->
                validator.validate("meu-segredo", signature, body));
    }

    @Test
    void rejeitaSegredoIncorreto() {
        String signature = validator.computeSignature(body);

        assertThrows(WebhookAuthenticationException.class, () ->
                validator.validate("outro", signature, body));
    }

    @Test
    void rejeitaSegredoAusente() {
        String signature = validator.computeSignature(body);

        assertThrows(WebhookAuthenticationException.class, () ->
                validator.validate(null, signature, body));
    }

    @Test
    void rejeitaAssinaturaAdulterada() {
        assertThrows(WebhookAuthenticationException.class, () ->
                validator.validate("meu-segredo", "AAAA", body));
    }

    @Test
    void rejeitaCorpoAlterado() {
        String signature = validator.computeSignature(body);
        byte[] tampered = "{\"event\":\"x\"}"
                .getBytes(StandardCharsets.UTF_8);

        assertThrows(WebhookAuthenticationException.class, () ->
                validator.validate("meu-segredo", signature, tampered));
    }

    @Test
    void rejeitaTudoQuandoNaoConfigurado() {
        WebhookSignatureValidator unconfigured =
                new WebhookSignatureValidator("", "");

        assertThrows(WebhookAuthenticationException.class, () ->
                unconfigured.validate("", "", body));
    }
}