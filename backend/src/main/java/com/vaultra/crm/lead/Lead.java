package com.vaultra.crm.lead;

import com.vaultra.crm.catalog.CatalogItem;
import com.vaultra.crm.common.Location;
import com.vaultra.crm.common.Uf;
import com.vaultra.crm.common.domain.TenantScopedEntity;
import com.vaultra.crm.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicUpdate;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * O {@link DynamicUpdate} grava só as colunas alteradas: quem edita o lead no mesmo instante em que alguém o assume
 * respondendo à conversa não desfaz o responsável.
 */
@Entity
@DynamicUpdate
@Table(name = "leads")
public class Lead extends TenantScopedEntity {

    @Column(nullable = false, length = 160)
    private String name;

    /** Somente dígitos, formato E.164 sem "+" (ver {@code PhoneNumbers}). */
    @Column(length = 32)
    private String phone;

    @Column(length = 254)
    private String email;

    /** Profissão ou, no caso de empresa, o ramo. */
    @Column(length = 80)
    private String occupation;

    @Column(length = 80)
    private String city;

    @Enumerated(EnumType.STRING)
    @Column(length = 2)
    private Uf state;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LeadSource source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LeadStatus status;

    @Column(columnDefinition = "text")
    private String notes;

    /** Responsável. Leads sem responsável (recém-chegados pelo WhatsApp ou pelo site) ficam visíveis para toda a equipe. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private User owner;

    /** Interesse principal, do catálogo da empresa. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "interest_id")
    private CatalogItem interest;

    // Campos opcionais de qualificação (V3). As observações ficam em "notes".

    @Enumerated(EnumType.STRING)
    @Column(name = "client_type", length = 2)
    private ClientType clientType;

    /** Patrimônio ou valor estimado. */
    @Column(name = "estimated_value", precision = 14, scale = 2)
    private BigDecimal estimatedValue;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private LeadTimeframe timeframe;

    protected Lead() {
    }

    public Lead(UUID tenantId, String name, LeadSource source) {
        super(tenantId);
        this.name = name;
        this.source = source;
        this.status = LeadStatus.NEW;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getOccupation() {
        return occupation;
    }

    public void setOccupation(String occupation) {
        this.occupation = occupation;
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

    public LeadSource getSource() {
        return source;
    }

    public void setSource(LeadSource source) {
        this.source = source;
    }

    public LeadStatus getStatus() {
        return status;
    }

    public void setStatus(LeadStatus status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public User getOwner() {
        return owner;
    }

    public void setOwner(User owner) {
        this.owner = owner;
    }

    public CatalogItem getInterest() {
        return interest;
    }

    public void setInterest(CatalogItem interest) {
        this.interest = interest;
    }

    public ClientType getClientType() {
        return clientType;
    }

    public void setClientType(ClientType clientType) {
        this.clientType = clientType;
    }

    public BigDecimal getEstimatedValue() {
        return estimatedValue;
    }

    public void setEstimatedValue(BigDecimal estimatedValue) {
        this.estimatedValue = estimatedValue;
    }

    public LeadTimeframe getTimeframe() {
        return timeframe;
    }

    public void setTimeframe(LeadTimeframe timeframe) {
        this.timeframe = timeframe;
    }
}
