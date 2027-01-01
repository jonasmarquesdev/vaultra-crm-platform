package com.vaultra.crm;

import com.vaultra.crm.config.AppProperties;

import java.time.Duration;
import java.util.Base64;
import java.util.List;

public final class TestProperties {

    public static final String WHATSAPP_APP_SECRET = "app-secret";

    private TestProperties() {
    }

    public static AppProperties create() {
        return new AppProperties(
                new AppProperties.Jwt(Base64.getEncoder().encodeToString(new byte[48]), "test",
                        Duration.ofMinutes(15), Duration.ofDays(30)),
                new AppProperties.Cors(List.of("http://localhost:3000")),
                new AppProperties.Billing(true, 3, "America/Sao_Paulo"),
                new AppProperties.Stripe(null, null, null, "http://s", "http://c", "http://p"),
                new AppProperties.WhatsApp("https://graph.facebook.com", "v23.0", "verify", WHATSAPP_APP_SECRET),
                new AppProperties.Encryption(Base64.getEncoder().encodeToString(new byte[32])),
                "http://localhost:8080");
    }
}
