package com.vaultra.crm.messaging.whatsapp;

import com.vaultra.crm.TestProperties;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;

class WhatsAppSignatureVerifierTest {

    private final WhatsAppSignatureVerifier verifier = new WhatsAppSignatureVerifier(TestProperties.create());
    private final byte[] body = "{\"object\":\"whatsapp_business_account\"}".getBytes(StandardCharsets.UTF_8);

    @Test
    void aceitaAssinaturaCorreta() throws Exception {
        assertThat(verifier.isValid(body, "sha256=" + hmac(body))).isTrue();
    }

    @Test
    void rejeitaCorpoAlterado() throws Exception {
        byte[] tampered = "{\"object\":\"outro\"}".getBytes(StandardCharsets.UTF_8);
        assertThat(verifier.isValid(tampered, "sha256=" + hmac(body))).isFalse();
    }

    @Test
    void rejeitaHeaderAusenteOuMalformado() {
        assertThat(verifier.isValid(body, null)).isFalse();
        assertThat(verifier.isValid(body, "md5=abc")).isFalse();
        assertThat(verifier.isValid(body, "sha256=nao-hex")).isFalse();
    }

    private static String hmac(byte[] data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(TestProperties.WHATSAPP_APP_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(data));
    }
}
