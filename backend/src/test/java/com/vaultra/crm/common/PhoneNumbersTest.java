package com.vaultra.crm.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PhoneNumbersTest {

    @Test
    void mantemSomenteDigitos() {
        assertThat(PhoneNumbers.normalize("+55 (11) 98888-7777")).isEqualTo("5511988887777");
    }

    @Test
    void vazioViraNulo() {
        assertThat(PhoneNumbers.normalize("  ")).isNull();
        assertThat(PhoneNumbers.normalize(null)).isNull();
    }

    @Test
    void telefoneDoSiteRecebeODdiDoBrasil() {
        assertThat(PhoneNumbers.normalizeWithCountryCode("(11) 98888-7777")).isEqualTo("5511988887777");
        assertThat(PhoneNumbers.normalizeWithCountryCode("011 3333-4444")).isEqualTo("551133334444");
        assertThat(PhoneNumbers.normalizeWithCountryCode("+55 11 98888-7777")).isEqualTo("5511988887777");
        // O DDD 55 (Santa Maria, RS) não é o DDI.
        assertThat(PhoneNumbers.normalizeWithCountryCode("(55) 98888-7777")).isEqualTo("5555988887777");
        assertThat(PhoneNumbers.normalizeWithCountryCode("+1 212 555 1234")).isEqualTo("12125551234");
        assertThat(PhoneNumbers.normalizeWithCountryCode("sem número")).isNull();
    }

    @Test
    void telefoneSemDddEstaIncompleto() {
        assertThat(PhoneNumbers.isComplete("5511988887777")).isTrue();
        assertThat(PhoneNumbers.isComplete("12125551234")).isTrue();
        assertThat(PhoneNumbers.isComplete(PhoneNumbers.normalizeWithCountryCode("98888-7777"))).isFalse();
        assertThat(PhoneNumbers.isComplete("5511988887777000")).isFalse();
        assertThat(PhoneNumbers.isComplete(null)).isFalse();
    }

    @Test
    void termoDeBuscaSoViraTelefoneQuandoNaoTemLetras() {
        assertThat(PhoneNumbers.searchDigits("(11) 98888-7")).isEqualTo("11988887");
        assertThat(PhoneNumbers.searchDigits("+55")).isEqualTo("55");
        assertThat(PhoneNumbers.searchDigits("Plano 2")).isNull();
        assertThat(PhoneNumbers.searchDigits("()")).isNull();
        assertThat(PhoneNumbers.searchDigits(null)).isNull();
    }
}
