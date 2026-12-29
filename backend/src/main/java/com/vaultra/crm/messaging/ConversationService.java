package com.vaultra.crm.messaging;

import com.vaultra.crm.common.PhoneNumbers;
import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.common.web.PageResponse;
import com.vaultra.crm.lead.Lead;
import com.vaultra.crm.lead.LeadOwnerChanged;
import com.vaultra.crm.lead.LeadService;
import com.vaultra.crm.messaging.ConversationDtos.ConversationCounts;
import com.vaultra.crm.messaging.ConversationDtos.ConversationFilter;
import com.vaultra.crm.messaging.ConversationDtos.ConversationSummary;
import com.vaultra.crm.messaging.ConversationDtos.MessageResponse;
import com.vaultra.crm.messaging.ConversationDtos.SendMessageRequest;
import com.vaultra.crm.messaging.MessageEnums.ConversationStatus;
import com.vaultra.crm.messaging.MessageEnums.MessageType;
import com.vaultra.crm.messaging.whatsapp.WhatsAppChannel;
import com.vaultra.crm.messaging.whatsapp.WhatsAppChannelRepository;
import com.vaultra.crm.messaging.whatsapp.WhatsAppGateway;
import com.vaultra.crm.messaging.whatsapp.WhatsAppGateway.ChannelCredentials;
import com.vaultra.crm.messaging.whatsapp.WhatsAppSendException;
import com.vaultra.crm.realtime.RealtimeEvent;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.security.SecretCipher;
import com.vaultra.crm.user.MembershipRepository;
import com.vaultra.crm.user.User;
import com.vaultra.crm.user.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Caixa de atendimento. As conversas são compartilhadas pela equipe da empresa (inbox comum): todos veem e respondem
 * todas. O responsável diz quem cuida do contato e recebe os avisos; é quem responde primeiro ou quem o administrador
 * escolher, e vale também para o lead.
 * <p>
 * Encerrar só tira a conversa da lista de abertas. Ela volta, com o mesmo responsável, quando alguém a reabre, o contato
 * escreve ou a equipe envia mensagem.
 */
@Service
public class ConversationService {

    private static final int MAX_HISTORY_PAGE = 100;

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final WhatsAppChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final MembershipRepository membershipRepository;
    private final LeadService leadService;
    private final WhatsAppGateway whatsAppGateway;
    private final SecretCipher secretCipher;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate transactionTemplate;
    private final ConversationNotifier notifier;

    public ConversationService(ConversationRepository conversationRepository, MessageRepository messageRepository,
                               WhatsAppChannelRepository channelRepository, UserRepository userRepository,
                               MembershipRepository membershipRepository, LeadService leadService,
                               WhatsAppGateway whatsAppGateway, SecretCipher secretCipher,
                               ApplicationEventPublisher events, TransactionTemplate transactionTemplate,
                               ConversationNotifier notifier) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.channelRepository = channelRepository;
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.leadService = leadService;
        this.whatsAppGateway = whatsAppGateway;
        this.secretCipher = secretCipher;
        this.events = events;
        this.transactionTemplate = transactionTemplate;
        this.notifier = notifier;
    }

    @Transactional(readOnly = true)
    public PageResponse<ConversationSummary> inbox(AuthenticatedUser user, ConversationFilter filter, String search,
                                                   Pageable pageable) {
        List<ConversationStatus> statuses = switch (filter) {
            case ALL -> List.of(ConversationStatus.values());
            case OPEN, MINE -> List.of(ConversationStatus.OPEN);
            case CLOSED -> List.of(ConversationStatus.CLOSED);
        };
        String term = search == null || search.isBlank() ? "" : "%" + search.trim().toLowerCase() + "%";
        String digits = PhoneNumbers.searchDigits(search);
        String phone = digits == null ? "" : "%" + digits + "%";
        Instant now = Instant.now();
        return PageResponse.of(conversationRepository.findInbox(user.tenantId(), statuses,
                        filter == ConversationFilter.MINE, user.userId(), term, phone, pageable),
                conversation -> ConversationSummary.of(conversation, now));
    }

    @Transactional(readOnly = true)
    public ConversationCounts counts(AuthenticatedUser user) {
        return new ConversationCounts(
                conversationRepository.countByTenantIdAndStatus(user.tenantId(), ConversationStatus.OPEN),
                conversationRepository.countByTenantIdAndStatusAndAssigneeId(user.tenantId(), ConversationStatus.OPEN,
                        user.userId()));
    }

    @Transactional(readOnly = true)
    public ConversationSummary get(AuthenticatedUser user, UUID conversationId) {
        return ConversationSummary.of(load(user, conversationId), Instant.now());
    }

    /** Quantidade de conversas com mensagem não lida. A caixa de entrada é comum: vale para toda a equipe. */
    @Transactional(readOnly = true)
    public long countUnread(AuthenticatedUser user) {
        return conversationRepository.countByTenantIdAndUnreadCountGreaterThan(user.tenantId(), 0);
    }

    /** Histórico em ordem cronológica. Para páginas anteriores, envie {@code before} = occurredAt mais antigo. */
    @Transactional(readOnly = true)
    public List<MessageResponse> history(AuthenticatedUser user, UUID conversationId, Instant before, int limit) {
        load(user, conversationId);
        int size = Math.min(Math.max(limit, 1), MAX_HISTORY_PAGE);
        List<Message> page = messageRepository.findHistory(user.tenantId(), conversationId,
                before == null ? Instant.now().plusSeconds(60) : before, PageRequest.of(0, size));
        return page.reversed().stream().map(MessageResponse::of).toList();
    }

    @Transactional
    public void markAsRead(AuthenticatedUser user, UUID conversationId) {
        Conversation conversation = lock(user, conversationId);
        conversation.markAsRead();
        publishUpdated(conversation);
    }

    /** Com mensagem não lida é recusado: ela sairia da lista de abertas sem ninguém ver. */
    @Transactional
    public ConversationSummary close(AuthenticatedUser user, UUID conversationId) {
        Conversation conversation = lock(user, conversationId);
        if (conversation.getUnreadCount() > 0) {
            throw new BusinessException("CONVERSATION_HAS_UNREAD_MESSAGES",
                    "Há mensagem não lida nesta conversa. Leia antes de encerrar.", HttpStatus.CONFLICT);
        }
        return changeStatus(conversation, ConversationStatus.CLOSED);
    }

    @Transactional
    public ConversationSummary reopen(AuthenticatedUser user, UUID conversationId) {
        return changeStatus(lock(user, conversationId), ConversationStatus.OPEN);
    }

    /** Passa a conversa, e o lead dela, para outra pessoa da equipe. Só o administrador (ver o controller). */
    @Transactional
    public ConversationSummary assign(AuthenticatedUser user, UUID conversationId, UUID assigneeId) {
        Conversation conversation = lock(user, conversationId);
        User current = conversation.getAssignee();
        if (current == null || !current.getId().equals(assigneeId)) {
            User assignee = membershipRepository.findActiveUser(user.tenantId(), assigneeId)
                    .orElseThrow(() -> new NotFoundException("Responsável"));
            changeAssignee(conversation, assignee);
            notifier.assigned(conversation, user.userId());
        }
        return ConversationSummary.of(conversation, Instant.now());
    }

    /** As conversas do lead acompanham o responsável por ele, seja qual for a tela em que a troca foi feita. */
    @EventListener
    public void followLeadOwner(LeadOwnerChanged event) {
        Lead lead = event.lead();
        conversationRepository.lockAllByLead(lead.getTenantId(), lead.getId()).forEach(conversation -> {
            conversation.setAssignee(lead.getOwner());
            publishUpdated(conversation);
        });
    }

    /** Abre (ou reaproveita) a conversa com o telefone de um lead para iniciar o atendimento pelo CRM. */
    @Transactional
    public ConversationSummary startWithLead(AuthenticatedUser user, UUID leadId) {
        Lead lead = leadService.loadAccessible(user, leadId);
        if (lead.getPhone() == null) {
            throw new BusinessException("LEAD_WITHOUT_PHONE", "O lead não possui telefone cadastrado");
        }
        WhatsAppChannel channel = activeChannel(user.tenantId());
        Conversation conversation = conversationRepository.findByTenantIdAndContactWaId(user.tenantId(), lead.getPhone())
                .orElseGet(() -> conversationRepository.save(
                        new Conversation(user.tenantId(), channel, lead.getPhone(), lead.getName(), lead)));
        return ConversationSummary.of(conversation, Instant.now());
    }

    /**
     * Envio em três passos para não segurar conexão do banco durante a chamada HTTP à Meta:
     * grava a mensagem como PENDING, chama a Cloud API e então marca SENT ou FAILED. Quando o WhatsApp aceita, quem
     * enviou assume a conversa, se ela ainda não tiver responsável.
     */
    public MessageResponse send(AuthenticatedUser user, UUID conversationId, SendMessageRequest request) {
        PreparedSend prepared = transactionTemplate.execute(status -> prepare(user, conversationId, request));

        String externalId = null;
        String error = null;
        try {
            externalId = request.type() == MessageType.TEMPLATE
                    ? whatsAppGateway.sendTemplate(prepared.credentials(), prepared.to(), request.templateName(),
                    request.languageCode() == null ? "pt_BR" : request.languageCode())
                    : whatsAppGateway.sendText(prepared.credentials(), prepared.to(), request.body());
        } catch (WhatsAppSendException e) {
            error = e.getMessage();
        }

        String sentId = externalId;
        String failure = error;
        return transactionTemplate.execute(status -> {
            if (sentId != null) {
                claim(user, conversationId);
            }
            Message message = messageRepository.findById(prepared.messageId()).orElseThrow();
            if (sentId != null) {
                message.markSent(sentId);
            } else {
                message.markFailed(failure);
            }
            MessageResponse response = MessageResponse.of(message);
            events.publishEvent(new RealtimeEvent(user.tenantId(), RealtimeEvent.MESSAGE_STATUS, response));
            if (sentId == null) {
                notifier.messageFailed(message, user.userId());
            }
            return response;
        });
    }

    private PreparedSend prepare(AuthenticatedUser user, UUID conversationId, SendMessageRequest request) {
        Conversation conversation = lock(user, conversationId);
        Instant now = Instant.now();
        if (request.type() == MessageType.TEXT && !conversation.isWithinCustomerServiceWindow(now)) {
            throw new BusinessException("OUTSIDE_SERVICE_WINDOW",
                    "Fora da janela de 24h do WhatsApp: envie um template aprovado para retomar a conversa");
        }
        WhatsAppChannel channel = conversation.getChannel() != null && conversation.getChannel().isActive()
                ? conversation.getChannel()
                : activeChannel(user.tenantId());

        String body = request.type() == MessageType.TEMPLATE ? "[template] " + request.templateName() : request.body();
        Message message = messageRepository.save(Message.outbound(conversation, request.type(), body,
                userRepository.getReferenceById(user.userId())));
        conversation.registerOutbound(body, now);

        events.publishEvent(new RealtimeEvent(user.tenantId(), RealtimeEvent.MESSAGE_CREATED, MessageResponse.of(message)));
        events.publishEvent(new RealtimeEvent(user.tenantId(), RealtimeEvent.CONVERSATION_UPDATED,
                ConversationSummary.of(conversation, now)));

        ChannelCredentials credentials = new ChannelCredentials(channel.getPhoneNumberId(),
                secretCipher.decrypt(channel.getAccessTokenEncrypted()));
        return new PreparedSend(message.getId(), conversation.getContactWaId(), credentials);
    }

    private void claim(AuthenticatedUser user, UUID conversationId) {
        conversationRepository.lockByIdAndTenantId(conversationId, user.tenantId())
                .filter(conversation -> conversation.getAssignee() == null)
                .ifPresent(conversation -> changeAssignee(conversation, userRepository.getReferenceById(user.userId())));
    }

    /** Com lead, a troca começa por ele e volta à conversa por {@link #followLeadOwner}. */
    private void changeAssignee(Conversation conversation, User assignee) {
        if (conversation.getLead() != null) {
            leadService.changeOwner(conversation.getLead(), assignee);
        } else {
            conversation.setAssignee(assignee);
            publishUpdated(conversation);
        }
    }

    private ConversationSummary changeStatus(Conversation conversation, ConversationStatus status) {
        if (conversation.getStatus() != status) {
            conversation.setStatus(status);
            publishUpdated(conversation);
        }
        return ConversationSummary.of(conversation, Instant.now());
    }

    private void publishUpdated(Conversation conversation) {
        events.publishEvent(new RealtimeEvent(conversation.getTenantId(), RealtimeEvent.CONVERSATION_UPDATED,
                ConversationSummary.of(conversation, Instant.now())));
    }

    private Conversation load(AuthenticatedUser user, UUID conversationId) {
        return conversationRepository.findByIdAndTenantId(conversationId, user.tenantId())
                .orElseThrow(() -> new NotFoundException("Conversa"));
    }

    /** Toda alteração parte daqui, e não de {@link #load}: ver {@link ConversationRepository#lockByIdAndTenantId}. */
    private Conversation lock(AuthenticatedUser user, UUID conversationId) {
        return conversationRepository.lockByIdAndTenantId(conversationId, user.tenantId())
                .orElseThrow(() -> new NotFoundException("Conversa"));
    }

    private WhatsAppChannel activeChannel(UUID tenantId) {
        return channelRepository.findByTenantId(tenantId)
                .filter(WhatsAppChannel::isActive)
                .orElseThrow(() -> new BusinessException("WHATSAPP_NOT_CONFIGURED",
                        "Nenhum número de WhatsApp configurado para a empresa"));
    }

    private record PreparedSend(UUID messageId, String to, ChannelCredentials credentials) {
    }
}
