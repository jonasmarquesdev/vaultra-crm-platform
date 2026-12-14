package com.vaultra.crm.messaging.whatsapp;

import com.vaultra.crm.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Número do WhatsApp Business (Cloud API) vinculado a uma empresa. O {@code phoneNumberId} identifica a empresa
 * nos webhooks recebidos da Meta; o access token fica cifrado (ver {@code SecretCipher}).
 */
@Entity
@Table(name = "whatsapp_channels")
public class WhatsAppChannel extends TenantScopedEntity {

    @Column(name = "phone_number_id", nullable = false, unique = true, length = 40)
    private String phoneNumberId;

    @Column(name = "display_phone_number", length = 32)
    private String displayPhoneNumber;

    @Column(name = "business_account_id", length = 40)
    private String businessAccountId;

    @Column(name = "access_token_encrypted", nullable = false, columnDefinition = "text")
    private String accessTokenEncrypted;

    @Column(nullable = false)
    private boolean active = true;

    protected WhatsAppChannel() {
    }

    public WhatsAppChannel(UUID tenantId) {
        super(tenantId);
    }

    public String getPhoneNumberId() {
        return phoneNumberId;
    }

    public void setPhoneNumberId(String phoneNumberId) {
        this.phoneNumberId = phoneNumberId;
    }

    public String getDisplayPhoneNumber() {
        return displayPhoneNumber;
    }

    public void setDisplayPhoneNumber(String displayPhoneNumber) {
        this.displayPhoneNumber = displayPhoneNumber;
    }

    public String getBusinessAccountId() {
        return businessAccountId;
    }

    public void setBusinessAccountId(String businessAccountId) {
        this.businessAccountId = businessAccountId;
    }

    public String getAccessTokenEncrypted() {
        return accessTokenEncrypted;
    }

    public void setAccessTokenEncrypted(String accessTokenEncrypted) {
        this.accessTokenEncrypted = accessTokenEncrypted;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
