package com.vaultra.crm.tenant;

import com.vaultra.crm.common.Location;
import com.vaultra.crm.common.Uf;
import com.vaultra.crm.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/**
 * Empresa cliente do SaaS. Todos os dados de negócio referenciam a empresa via {@code tenant_id}.
 */
@Entity
@Table(name = "tenants")
public class Tenant extends BaseEntity {

    /** Por quanto tempo uma empresa excluída ainda pode ser restaurada. Depois, os dados são apagados. */
    public static final Duration RETENTION = Duration.ofDays(30);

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

    /** Quando um administrador excluiu a empresa, que ainda pode ser restaurada. Nulo = em uso. */
    @Column(name = "archived_at")
    private Instant archivedAt;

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

    /** Começo dos últimos {@code days} dias, no fuso da empresa: hoje inteiro e os dias anteriores, desde 00:00. */
    public Instant startOfLastDays(int days) {
        ZoneId zone = zoneId();
        return LocalDate.now(zone).minusDays(days - 1L).atStartOfDay(zone).toInstant();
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

    public void setLocation(Location location) {
        this.city = location.city();
        this.state = location.state();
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

    public void archive() {
        // A precisão do banco: a data informada agora é a mesma lida depois.
        this.archivedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public void restore() {
        this.archivedAt = null;
    }

    public boolean isArchived() {
        return archivedAt != null;
    }

    /** Quando os dados serão apagados; nulo se a empresa não foi excluída. */
    public Instant getPurgeAt() {
        return purgeAt(archivedAt);
    }

    public static Instant purgeAt(Instant archivedAt) {
        return archivedAt == null ? null : archivedAt.plus(RETENTION);
    }
}
