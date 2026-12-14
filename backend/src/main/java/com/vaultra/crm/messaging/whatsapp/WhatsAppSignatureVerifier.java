package com.vaultra.crm.messaging.whatsapp;

import com.vaultra.crm.config.AppProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Valida o header {@code X-Hub-Signature-256} (HMAC-SHA256 do corpo bruto com o App Secret da Meta).
 */
@Component
public class WhatsAppSignatureVerifier {

    private static final String PREFIX = "sha256=";

    private final String appSecret;

    public WhatsAppSignatureVerifier(AppProperties properties) {
        this.appSecret = properties.whatsapp().appSecret();
    }

    public boolean isValid(byte[] rawBody, String signatureHeader) {
        if (appSecret == null || appSecret.isBlank() || signatureHeader == null || !signatureHeader.startsWith(PREFIX)) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(appSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal(rawBody);
            byte[] received = HexFormat.of().parseHex(signatureHeader.substring(PREFIX.length()));
            return MessageDigest.isEqual(expected, received);
        } catch (IllegalArgumentException e) {
            return false;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
