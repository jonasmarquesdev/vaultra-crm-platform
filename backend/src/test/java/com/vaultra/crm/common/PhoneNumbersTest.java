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
    void termoDeBuscaSoViraTelefoneQuandoNaoTemLetras() {
        assertThat(PhoneNumbers.searchDigits("(11) 98888-7")).isEqualTo("11988887");
        assertThat(PhoneNumbers.searchDigits("+55")).isEqualTo("55");
        assertThat(PhoneNumbers.searchDigits("Plano 2")).isNull();
        assertThat(PhoneNumbers.searchDigits("()")).isNull();
        assertThat(PhoneNumbers.searchDigits(null)).isNull();
    }
}
