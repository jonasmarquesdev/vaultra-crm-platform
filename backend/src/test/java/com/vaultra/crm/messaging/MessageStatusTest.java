package com.vaultra.crm.messaging;

import com.vaultra.crm.messaging.MessageEnums.MessageStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MessageStatusTest {

    @Test
    void avancaNoCicloDeEntrega() {
        assertThat(MessageStatus.SENT.canTransitionTo(MessageStatus.DELIVERED)).isTrue();
        assertThat(MessageStatus.DELIVERED.canTransitionTo(MessageStatus.READ)).isTrue();
        assertThat(MessageStatus.SENT.canTransitionTo(MessageStatus.READ)).isTrue();
    }

    @Test
    void naoRegrideQuandoStatusChegaForaDeOrdem() {
        assertThat(MessageStatus.READ.canTransitionTo(MessageStatus.DELIVERED)).isFalse();
        assertThat(MessageStatus.DELIVERED.canTransitionTo(MessageStatus.SENT)).isFalse();
    }

    @Test
    void falhaEhTerminal() {
        assertThat(MessageStatus.SENT.canTransitionTo(MessageStatus.FAILED)).isTrue();
        assertThat(MessageStatus.FAILED.canTransitionTo(MessageStatus.READ)).isFalse();
    }

    @Test
    void mapeiaStatusDaCloudApi() {
        assertThat(MessageStatus.fromWhatsApp("delivered")).isEqualTo(MessageStatus.DELIVERED);
        assertThat(MessageStatus.fromWhatsApp("read")).isEqualTo(MessageStatus.READ);
        assertThat(MessageStatus.fromWhatsApp("failed")).isEqualTo(MessageStatus.FAILED);
    }
}
