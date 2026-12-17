package com.vaultra.crm.messaging.whatsapp;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WhatsAppChannelRepository extends JpaRepository<WhatsAppChannel, UUID> {

    /** Usado pelo webhook, depois de vincular à transação a empresa dona do número (TenantLookup + RLS). */
    Optional<WhatsAppChannel> findByPhoneNumberIdAndActiveTrue(String phoneNumberId);

    Optional<WhatsAppChannel> findByTenantId(UUID tenantId);
}
