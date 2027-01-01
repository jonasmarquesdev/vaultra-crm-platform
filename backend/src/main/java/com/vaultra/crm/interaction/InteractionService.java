package com.vaultra.crm.interaction;

import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.common.web.UserRef;
import com.vaultra.crm.interaction.InteractionDtos.InteractionChange;
import com.vaultra.crm.interaction.InteractionDtos.InteractionRequest;
import com.vaultra.crm.interaction.InteractionDtos.TimelineEntry;
import com.vaultra.crm.interaction.InteractionDtos.TimelineSource;
import com.vaultra.crm.lead.Lead;
import com.vaultra.crm.lead.LeadService;
import com.vaultra.crm.messaging.MessageEnums.MessageDirection;
import com.vaultra.crm.messaging.MessageEnums.MessageType;
import com.vaultra.crm.realtime.RealtimeEvent;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.user.Membership;
import com.vaultra.crm.user.MembershipRepository;
import com.vaultra.crm.user.User;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Histórico de relacionamento. A linha do tempo junta as interações registradas pela equipe com as mensagens
 * do WhatsApp das conversas vinculadas ao lead (lidas direto da caixa de atendimento, sem cópia).
 */
@Service
public class InteractionService {

    public static final int MAX_TIMELINE = 200;
    private static final Duration CLOCK_TOLERANCE = Duration.ofMinutes(5);

    private final InteractionRepository interactionRepository;
    private final LeadService leadService;
    private final MembershipRepository membershipRepository;
    private final JdbcClient jdbc;
    private final ApplicationEventPublisher events;

    public InteractionService(InteractionRepository interactionRepository, LeadService leadService,
                              MembershipRepository membershipRepository, JdbcClient jdbc, ApplicationEventPublisher events) {
        this.interactionRepository = interactionRepository;
        this.leadService = leadService;
        this.membershipRepository = membershipRepository;
        this.jdbc = jdbc;
        this.events = events;
    }

    /** Linha do tempo em ordem cronológica decrescente (mais recente primeiro). */
    @Transactional(readOnly = true)
    public List<TimelineEntry> timeline(AuthenticatedUser user, UUID leadId, int limit) {
        Lead lead = leadService.loadAccessible(user, leadId);
        int size = Math.min(Math.max(limit, 1), MAX_TIMELINE);

        List<TimelineEntry> entries = new ArrayList<>();
        interactionRepository.findByTenantIdAndLeadIdOrderByOccurredAtDesc(user.tenantId(), lead.getId(),
                        PageRequest.of(0, size))
                .forEach(interaction -> entries.add(TimelineEntry.of(interaction)));
        entries.addAll(whatsAppMessages(user.tenantId(), lead.getId(), size));

        return entries.stream()
                .sorted(Comparator.comparing(TimelineEntry::occurredAt).reversed())
                .limit(size)
                .toList();
    }

    @Transactional
    public TimelineEntry create(AuthenticatedUser user, UUID leadId, InteractionRequest request) {
        Lead lead = leadService.loadAccessible(user, leadId);
        if (request.type() == InteractionType.WEBSITE) {
            throw new BusinessException("INTERACTION_TYPE_RESERVED",
                    "Este tipo é só para o que chega pelo formulário do site");
        }
        Instant now = Instant.now();
        Instant occurredAt = request.occurredAt() == null ? now : request.occurredAt();
        if (occurredAt.isAfter(now.plus(CLOCK_TOLERANCE))) {
            throw new BusinessException("INTERACTION_IN_FUTURE",
                    "O histórico registra o que já aconteceu. Para algo futuro, crie uma tarefa.");
        }
        User author = membershipRepository.findByTenantIdAndUserId(user.tenantId(), user.userId())
                .map(Membership::getUser)
                .orElseThrow(() -> new NotFoundException("Usuário"));
        Interaction interaction = interactionRepository.save(new Interaction(user.tenantId(), lead, author,
                request.type(), request.summary().trim(), occurredAt));
        publishChange(interaction);
        return TimelineEntry.of(interaction);
    }

    /** O que o próprio lead escreveu no formulário do site. Roda na transação do envio, sem usuário. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordFromSite(Lead lead, String summary) {
        publishChange(interactionRepository.save(new Interaction(lead.getTenantId(), lead, null,
                InteractionType.WEBSITE, summary, Instant.now())));
    }

    /** O autor ou o administrador podem excluir um registro. */
    @Transactional
    public void delete(AuthenticatedUser user, UUID id) {
        Interaction interaction = interactionRepository.findByIdAndTenantId(id, user.tenantId())
                .orElseThrow(() -> new NotFoundException("Interação"));
        leadService.loadAccessible(user, interaction.getLead().getId());
        boolean isAuthor = interaction.getAuthor() != null && interaction.getAuthor().getId().equals(user.userId());
        if (!user.isAdmin() && !isAuthor) {
            throw new BusinessException("FORBIDDEN", "Só o autor ou o administrador podem excluir este registro",
                    HttpStatus.FORBIDDEN);
        }
        publishChange(interaction);
        interactionRepository.delete(interaction);
    }

    private List<TimelineEntry> whatsAppMessages(UUID tenantId, UUID leadId, int limit) {
        return jdbc.sql("""
                        select m.id, m.direction, m.type, m.body, m.occurred_at, u.id as author_id, u.name as author_name
                        from messages m
                        join conversations c on c.id = m.conversation_id
                        left join users u on u.id = m.sent_by_id
                        where c.tenant_id = :tenant and c.lead_id = :lead and m.tenant_id = :tenant
                        order by m.occurred_at desc
                        limit :limit
                        """)
                .param("tenant", tenantId)
                .param("lead", leadId)
                .param("limit", limit)
                .query((rs, rowNum) -> {
                    UUID authorId = rs.getObject("author_id", UUID.class);
                    return new TimelineEntry(
                            rs.getObject("id", UUID.class),
                            TimelineSource.WHATSAPP,
                            null,
                            MessageDirection.valueOf(rs.getString("direction")),
                            MessageType.valueOf(rs.getString("type")),
                            rs.getString("body"),
                            rs.getTimestamp("occurred_at").toInstant(),
                            authorId == null ? null : new UserRef(authorId, rs.getString("author_name")));
                })
                .list();
    }

    private void publishChange(Interaction interaction) {
        events.publishEvent(new RealtimeEvent(interaction.getTenantId(), RealtimeEvent.INTERACTION_UPDATED,
                new InteractionChange(interaction.getId(), interaction.getLead().getId())));
    }
}
