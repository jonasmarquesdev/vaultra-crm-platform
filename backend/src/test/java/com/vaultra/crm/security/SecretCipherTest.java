package com.vaultra.crm.security;

import com.vaultra.crm.TestProperties;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecretCipherTest {

    private final SecretCipher cipher = new SecretCipher(TestProperties.create());

    @Test
    void cifraEDecifra() {
        String encrypted = cipher.encrypt("EAAG-token");
        assertThat(encrypted).doesNotContain("EAAG");
        assertThat(cipher.decrypt(encrypted)).isEqualTo("EAAG-token");
    }

    @Test
    void usaIvAleatorio() {
        assertThat(cipher.encrypt("mesmo")).isNotEqualTo(cipher.encrypt("mesmo"));
    }

    @Test
    void detectaAdulteracao() {
        byte[] bytes = Base64.getDecoder().decode(cipher.encrypt("segredo"));
        bytes[bytes.length - 1] ^= 1;
        String tampered = Base64.getEncoder().encodeToString(bytes);
        assertThatThrownBy(() -> cipher.decrypt(tampered)).isInstanceOf(IllegalStateException.class);
    }
}
