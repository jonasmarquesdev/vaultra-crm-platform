package com.vaultra.crm.billing;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Registro de eventos do Stripe já processados: o Stripe entrega "pelo menos uma vez", então o mesmo evento
 * pode chegar repetido.
 */
@Entity
@Table(name = "stripe_events")
public class ProcessedStripeEvent {

    @Id
    @Column(length = 255)
    private String id;

    @Column(nullable = false, length = 100)
    private String type;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected ProcessedStripeEvent() {
    }

    public ProcessedStripeEvent(String id, String type) {
        this.id = id;
        this.type = type;
        this.processedAt = Instant.now();
    }
}
