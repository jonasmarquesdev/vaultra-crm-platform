package com.vaultra.crm.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Page<Notification> findByTenantIdAndRecipientIdOrderByOccurredAtDescIdAsc(UUID tenantId, UUID recipientId,
                                                                              Pageable pageable);

    long countByTenantIdAndRecipientIdAndReadAtIsNull(UUID tenantId, UUID recipientId);

    Optional<Notification> findByIdAndTenantIdAndRecipientId(UUID id, UUID tenantId, UUID recipientId);

    @Modifying
    @Query("""
            update Notification n set n.readAt = :now
            where n.tenantId = :tenantId and n.recipientId = :recipientId and n.readAt is null
            """)
    int markAllAsRead(UUID tenantId, UUID recipientId, Instant now);

    /** Limpeza de todas as empresas pela função SECURITY DEFINER da V6: a tarefa agendada não tem empresa (RLS). */
    @Query(value = "select app_purge_old_notifications(:threshold)", nativeQuery = true)
    long purgeCreatedBefore(Instant threshold);
}
