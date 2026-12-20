package com.vaultra.crm.messaging;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    @EntityGraph(attributePaths = {"lead", "channel"})
    Optional<Conversation> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Conversation> findByTenantIdAndContactWaId(UUID tenantId, String contactWaId);

    long countByTenantIdAndUnreadCountGreaterThan(UUID tenantId, int unreadCount);

    /** {@code search} e {@code phone} já vêm com os curingas do LIKE; vazios são ignorados. */
    @EntityGraph(attributePaths = "lead")
    @Query("""
            select c from Conversation c
            where c.tenantId = :tenantId
              and (:search = '' or lower(c.contactName) like :search
                   or (:phone <> '' and c.contactWaId like :phone))
            order by c.lastMessageAt desc nulls last
            """)
    Page<Conversation> findInbox(UUID tenantId, String search, String phone, Pageable pageable);
}
