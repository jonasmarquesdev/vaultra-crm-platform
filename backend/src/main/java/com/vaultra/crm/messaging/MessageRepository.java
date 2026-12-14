package com.vaultra.crm.messaging;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {

    boolean existsByExternalId(String externalId);

    @EntityGraph(attributePaths = "conversation")
    Optional<Message> findByExternalId(String externalId);

    /** Histórico paginado por cursor ({@code before}): mais recentes primeiro. */
    @EntityGraph(attributePaths = "sentBy")
    @Query("""
            select m from Message m
            where m.tenantId = :tenantId and m.conversation.id = :conversationId and m.occurredAt < :before
            order by m.occurredAt desc
            """)
    List<Message> findHistory(UUID tenantId, UUID conversationId, Instant before, Pageable pageable);
}
