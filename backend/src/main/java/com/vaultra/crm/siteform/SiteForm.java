package com.vaultra.crm.siteform;

import com.vaultra.crm.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/**
 * Formulário de captura de leads do site da empresa. A chave identifica a empresa no envio e fica visível no código do
 * site, então não é segredo: só os domínios liberados podem enviar.
 */
@Entity
@Table(name = "site_forms")
public class SiteForm extends TenantScopedEntity {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int KEY_BYTES = 16;

    @Column(name = "public_key", nullable = false, unique = true, length = 40)
    private String publicKey;

    /** Ver {@link SiteDomains}. */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "allowed_domains", nullable = false, length = 253)
    private List<String> allowedDomains = List.of();

    @Column(nullable = false)
    private boolean active = true;

    protected SiteForm() {
    }

    public SiteForm(UUID tenantId) {
        super(tenantId);
        renewKey();
    }

    /** O código que está no site deixa de funcionar até ser trocado pelo novo. */
    public void renewKey() {
        byte[] bytes = new byte[KEY_BYTES];
        RANDOM.nextBytes(bytes);
        this.publicKey = HexFormat.of().formatHex(bytes);
    }

    public String getPublicKey() {
        return publicKey;
    }

    public List<String> getAllowedDomains() {
        return allowedDomains;
    }

    public void setAllowedDomains(List<String> allowedDomains) {
        this.allowedDomains = List.copyOf(allowedDomains);
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
