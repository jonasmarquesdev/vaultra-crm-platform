package com.vaultra.crm.messaging;

import com.vaultra.crm.messaging.MessageEnums.ConversationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    @EntityGraph(attributePaths = {"lead", "channel", "assignee"})
    Optional<Conversation> findByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByIdAndTenantId(UUID id, UUID tenantId);

    /**
     * Para alterar a conversa: a linha fica bloqueada até o fim da transação. Sem isso, duas pessoas assumiriam ao
     * responder juntas, mensagens que chegam juntas contariam como uma só, e a que chega enquanto alguém encerra a
     * conversa ficaria escondida.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Conversation c where c.id = :id and c.tenantId = :tenantId")
    Optional<Conversation> lockByIdAndTenantId(UUID id, UUID tenantId);

    /** O bloqueio vem na mesma ordem de {@link #lockByIdAndTenantId} (conversa, depois lead): sem isso, haveria deadlock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Conversation c where c.tenantId = :tenantId and c.lead.id = :leadId order by c.id")
    List<Conversation> lockAllByLead(UUID tenantId, UUID leadId);

    Optional<Conversation> findByTenantIdAndContactWaId(UUID tenantId, String contactWaId);

    /** Mesmo bloqueio de {@link #lockByIdAndTenantId}, para a mensagem que chega do contato. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Conversation c where c.tenantId = :tenantId and c.contactWaId = :contactWaId")
    Optional<Conversation> lockByContact(UUID tenantId, String contactWaId);

    long countByTenantIdAndUnreadCountGreaterThan(UUID tenantId, int unreadCount);

    long countByTenantIdAndStatus(UUID tenantId, ConversationStatus status);

    long countByTenantIdAndStatusAndAssigneeId(UUID tenantId, ConversationStatus status, UUID assigneeId);

    /**
     * @param onlyMine só as que têm {@code userId} como responsável
     * @param search   já com os curingas do LIKE, assim como {@code phone}; vazios são ignorados
     */
    @EntityGraph(attributePaths = {"lead", "assignee"})
    @Query("""
            select c from Conversation c
            where c.tenantId = :tenantId
              and c.status in :statuses
              and (:onlyMine = false or c.assignee.id = :userId)
              and (:search = '' or lower(c.contactName) like :search
                   or (:phone <> '' and c.contactWaId like :phone))
            order by c.lastMessageAt desc nulls last
            """)
    Page<Conversation> findInbox(UUID tenantId, Collection<ConversationStatus> statuses, boolean onlyMine, UUID userId,
                                 String search, String phone, Pageable pageable);
}
