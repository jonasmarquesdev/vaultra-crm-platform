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
}
