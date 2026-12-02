package com.payment.abacatePay.webhook;

import com.payment.abacatePay.exception.WebhookAuthenticationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * Valida a autenticidade dos webhooks da AbacatePay:
 * 1) X-Webhook-Secret (ou ?webhookSecret=) igual ao segredo configurado;
 * 2) X-Webhook-Signature = base64(HMAC-SHA256(corpo bruto, chave pública da AbacatePay)).
 * As comparações são feitas em tempo constante.
 */
@Component
public class WebhookSignatureValidator {

    private static final Logger log =
            LoggerFactory.getLogger(WebhookSignatureValidator.class);

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final String webhookSecret;
    private final String publicKey;

    public WebhookSignatureValidator(
            @Value("${abacatepay.webhook.secret:}") String webhookSecret,
            @Value("${abacatepay.webhook.public-key:}") String publicKey
    ) {
        this.webhookSecret = webhookSecret;
        this.publicKey = publicKey;
    }

    public void validate(
            String receivedSecret,
            String receivedSignature,
            byte[] rawBody
    ) {
        if (webhookSecret.isBlank() || publicKey.isBlank()) {
            log.error(
                    "Webhook rejeitado: abacatepay.webhook.secret e/ou "
                            + "abacatepay.webhook.public-key não configurados"
            );
            throw new WebhookAuthenticationException(
                    "Validação de webhook não configurada"
            );
        }

        if (!constantTimeEquals(webhookSecret, receivedSecret)) {
            throw new WebhookAuthenticationException(
                    "Segredo do webhook inválido"
            );
        }

        if (!constantTimeEquals(
                computeSignature(rawBody),
                receivedSignature
        )) {
            throw new WebhookAuthenticationException(
                    "Assinatura do webhook inválida"
            );
        }
    }

    String computeSignature(byte[] rawBody) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(
                    publicKey.getBytes(StandardCharsets.UTF_8),
                    HMAC_ALGORITHM
            ));
            return Base64.getEncoder()
                    .encodeToString(mac.doFinal(rawBody));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(
                    "Falha ao calcular a assinatura HMAC", exception
            );
        }
    }

    private boolean constantTimeEquals(String expected, String received) {
        if (received == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                received.getBytes(StandardCharsets.UTF_8)
        );
    }
}
