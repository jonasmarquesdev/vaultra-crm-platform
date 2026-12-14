package com.vaultra.crm.billing;

import com.vaultra.crm.tenant.SubscriptionStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class StripeSubscriptionMapperTest {

    @ParameterizedTest
    @CsvSource({
            "active, ACTIVE",
            "trialing, ACTIVE",
            "past_due, PAST_DUE",
            "unpaid, PAST_DUE",
            "canceled, CANCELED",
            "incomplete_expired, CANCELED",
            "incomplete, INCOMPLETE",
            "paused, INCOMPLETE"
    })
    void mapeiaStatusDoStripe(String stripeStatus, SubscriptionStatus expected) {
        assertThat(StripeSubscriptionMapper.toStatus(stripeStatus)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({"ACTIVE, true", "PAST_DUE, true", "INCOMPLETE, false", "CANCELED, false"})
    void liberaAcessoSomenteComAssinaturaVigente(SubscriptionStatus status, boolean grantsAccess) {
        assertThat(status.grantsAccess()).isEqualTo(grantsAccess);
    }
}
