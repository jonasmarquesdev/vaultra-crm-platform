package com.vaultra.crm.messaging.whatsapp;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WhatsAppChannelRepository extends JpaRepository<WhatsAppChannel, UUID> {

    /** Usado pelo webhook: o tenant é descoberto a partir do número que recebeu a mensagem. */
    Optional<WhatsAppChannel> findByPhoneNumberIdAndActiveTrue(String phoneNumberId);

    Optional<WhatsAppChannel> findByTenantId(UUID tenantId);

    boolean existsByPhoneNumberIdAndTenantIdNot(String phoneNumberId, UUID tenantId);
}
