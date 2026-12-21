package com.vaultra.crm.tenant;

import com.vaultra.crm.common.Uf;
import com.vaultra.crm.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.ZoneId;

/**
 * Empresa cliente do SaaS. Todos os dados de negócio referenciam a empresa via {@code tenant_id}.
 */
@Entity
@Table(name = "tenants")
public class Tenant extends BaseEntity {

    @Column(nullable = false, length = 160)
    private String name;

    @Column(length = 80)
    private String city;

    @Enumerated(EnumType.STRING)
    @Column(length = 2)
    private Uf state;

    @Column(nullable = false, length = 40)
    private String timezone;

    @Enumerated(EnumType.STRING)
    @Column(name = "subscription_status", nullable = false, length = 20)
    private SubscriptionStatus subscriptionStatus;

    @Column(name = "seat_limit", nullable = false)
    private int seatLimit;

    @Column(name = "stripe_customer_id", length = 64)
    private String stripeCustomerId;

    @Column(name = "stripe_subscription_id", length = 64)
    private String stripeSubscriptionId;

    @Column(name = "current_period_end")
    private Instant currentPeriodEnd;

    protected Tenant() {
    }

    public Tenant(String name, String timezone, int seatLimit) {
        this.name = name;
        this.timezone = timezone;
        this.seatLimit = seatLimit;
        this.subscriptionStatus = SubscriptionStatus.INCOMPLETE;
    }

    public ZoneId zoneId() {
        return ZoneId.of(timezone);
    }

    public void applySubscription(String subscriptionId, SubscriptionStatus status, int seatLimit, Instant currentPeriodEnd) {
        this.stripeSubscriptionId = subscriptionId;
        this.subscriptionStatus = status;
        this.seatLimit = Math.max(1, seatLimit);
        this.currentPeriodEnd = currentPeriodEnd;
    }

    public String getName() {
        return name;
    }

    public String getCity() {
        return city;
    }

    public Uf getState() {
        return state;
    }

    /** Cidade e UF são preenchidas ou apagadas juntas. */
    public void setLocation(String city, Uf state) {
        this.city = city;
        this.state = state;
    }

    public String getTimezone() {
        return timezone;
    }

    public SubscriptionStatus getSubscriptionStatus() {
        return subscriptionStatus;
    }

    public void setSubscriptionStatus(SubscriptionStatus subscriptionStatus) {
        this.subscriptionStatus = subscriptionStatus;
    }

    public int getSeatLimit() {
        return seatLimit;
    }

    public String getStripeCustomerId() {
        return stripeCustomerId;
    }

    public void setStripeCustomerId(String stripeCustomerId) {
        this.stripeCustomerId = stripeCustomerId;
    }

    public String getStripeSubscriptionId() {
        return stripeSubscriptionId;
    }

    public Instant getCurrentPeriodEnd() {
        return currentPeriodEnd;
    }
}
