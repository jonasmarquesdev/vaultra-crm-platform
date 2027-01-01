package com.vaultra.crm.siteform;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface SiteFormRepository extends JpaRepository<SiteForm, UUID> {

    Optional<SiteForm> findByTenantId(UUID tenantId);

    /**
     * Bloqueia o formulário até o fim da transação: dois envios iguais ao mesmo tempo (clique duplo) entram um depois do
     * outro, e o segundo já encontra o lead criado pelo primeiro.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from SiteForm f where f.publicKey = :publicKey")
    Optional<SiteForm> lockByPublicKey(String publicKey);
}
