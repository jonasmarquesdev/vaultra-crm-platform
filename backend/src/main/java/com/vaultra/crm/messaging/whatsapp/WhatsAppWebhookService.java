package com.vaultra.crm.messaging.whatsapp;

import com.vaultra.crm.lead.Lead;
import com.vaultra.crm.lead.LeadDtos.LeadChange;
import com.vaultra.crm.lead.LeadDtos.LeadReceived;
import com.vaultra.crm.lead.LeadRepository;
import com.vaultra.crm.lead.LeadSource;
import com.vaultra.crm.messaging.Conversation;
import com.vaultra.crm.messaging.ConversationDtos.ConversationSummary;
import com.vaultra.crm.messaging.ConversationDtos.MessageResponse;
import com.vaultra.crm.messaging.ConversationNotifier;
import com.vaultra.crm.messaging.ConversationRepository;
import com.vaultra.crm.messaging.Message;
import com.vaultra.crm.messaging.MessageEnums.MessageStatus;
import com.vaultra.crm.messaging.MessageEnums.MessageType;
import com.vaultra.crm.messaging.MessageRepository;
import com.vaultra.crm.messaging.whatsapp.WhatsAppWebhookPayload.Change;
import com.vaultra.crm.messaging.whatsapp.WhatsAppWebhookPayload.Contact;
import com.vaultra.crm.messaging.whatsapp.WhatsAppWebhookPayload.Entry;
import com.vaultra.crm.messaging.whatsapp.WhatsAppWebhookPayload.InboundMessage;
import com.vaultra.crm.messaging.whatsapp.WhatsAppWebhookPayload.Status;
import com.vaultra.crm.messaging.whatsapp.WhatsAppWebhookPayload.Value;
import com.vaultra.crm.realtime.RealtimeEvent;
import com.vaultra.crm.security.TenantLookup;
import com.vaultra.crm.security.TenantScope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Processa webhooks da Cloud API: identifica a empresa pelo {@code phone_number_id}, cria/atualiza a conversa
 * (e o lead, se o contato for novo), grava mensagens de forma idempotente e atualiza status de entrega.
 */
@Service
public class WhatsAppWebhookService {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppWebhookService.class);

    private final WhatsAppChannelRepository channelRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final LeadRepository leadRepository;
    private final ApplicationEventPublisher events;
    private final TenantLookup tenantLookup;
    private final TenantScope tenantScope;
    private final TransactionTemplate transactionTemplate;
    private final ConversationNotifier notifier;

    public WhatsAppWebhookService(WhatsAppChannelRepository channelRepository,
                                  ConversationRepository conversationRepository, MessageRepository messageRepository,
                                  LeadRepository leadRepository, ApplicationEventPublisher events,
                                  TenantLookup tenantLookup, TenantScope tenantScope,
                                  TransactionTemplate transactionTemplate, ConversationNotifier notifier) {
        this.channelRepository = channelRepository;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.leadRepository = leadRepository;
        this.events = events;
        this.tenantLookup = tenantLookup;
        this.tenantScope = tenantScope;
        this.transactionTemplate = transactionTemplate;
        this.notifier = notifier;
    }

    /**
     * Um mesmo payload pode trazer números de empresas diferentes. Cada número é processado na própria transação,
     * vinculada à empresa dona dele (RLS). Se um falhar, a Meta reenvia o payload e os já gravados são ignorados
     * pela idempotência do {@code wamid}.
     */
    public void process(WhatsAppWebhookPayload payload) {
        if (payload.entry() == null) {
            return;
        }
        for (Entry entry : payload.entry()) {
            for (Change change : nullSafe(entry.changes())) {
                if ("messages".equals(change.field()) && change.value() != null && change.value().metadata() != null) {
                    transactionTemplate.executeWithoutResult(status -> processValue(change.value()));
                }
            }
        }
    }

    private void processValue(Value value) {
        String phoneNumberId = value.metadata().phoneNumberId();
        tenantLookup.byWhatsAppPhoneNumberId(phoneNumberId).ifPresent(tenantScope::bind);
        Optional<WhatsAppChannel> channel = channelRepository.findByPhoneNumberIdAndActiveTrue(phoneNumberId);
        if (channel.isEmpty()) {
            log.warn("Webhook do WhatsApp para phone_number_id sem empresa vinculada: {}", phoneNumberId);
            return;
        }
        for (InboundMessage inbound : nullSafe(value.messages())) {
            handleInbound(channel.get(), inbound, contactName(value.contacts(), inbound.from()));
        }
        for (Status status : nullSafe(value.statuses())) {
            handleStatus(channel.get(), status);
        }
    }

    private void handleInbound(WhatsAppChannel channel, InboundMessage inbound, String contactName) {
        if (inbound.id() == null || messageRepository.existsByExternalId(inbound.id())) {
            return; // a Meta reenvia webhooks; a mensagem já foi registrada
        }
        Optional<Conversation> existing = conversationRepository
                .findByTenantIdAndContactWaId(channel.getTenantId(), inbound.from());
        Optional<Lead> knownLead = existing.isPresent() ? Optional.empty() : leadRepository
                .findFirstByTenantIdAndPhoneOrderByCreatedAtAsc(channel.getTenantId(), inbound.from());
        Conversation conversation = existing.orElseGet(() -> conversationRepository.save(
                new Conversation(channel.getTenantId(), channel, inbound.from(), contactName,
                        knownLead.orElseGet(() -> createLead(channel, inbound.from(), contactName)))));
        if (conversation.getContactName() == null && contactName != null) {
            conversation.setContactName(contactName);
        }

        MessageType type = MessageType.fromWhatsApp(inbound.type());
        String body = type == MessageType.TEXT && inbound.text() != null
                ? inbound.text().body()
                : "[" + (inbound.type() == null ? "mensagem" : inbound.type()) + " não suportado(a) no MVP]";
        Instant occurredAt = parseTimestamp(inbound.timestamp());

        Message message = messageRepository.save(Message.inbound(conversation, type, body, inbound.id(), occurredAt));
        conversation.registerInbound(body, occurredAt);

        events.publishEvent(new RealtimeEvent(channel.getTenantId(), RealtimeEvent.MESSAGE_CREATED,
                MessageResponse.of(message)));
        events.publishEvent(new RealtimeEvent(channel.getTenantId(), RealtimeEvent.CONVERSATION_UPDATED,
                ConversationSummary.of(conversation, Instant.now())));
        if (existing.isEmpty()) {
            boolean leadCreated = knownLead.isEmpty();
            if (leadCreated) {
                publishNewLead(conversation);
            }
            notifier.contactWrote(conversation, leadCreated);
        }
    }

    private void publishNewLead(Conversation conversation) {
        Lead lead = conversation.getLead();
        events.publishEvent(new RealtimeEvent(lead.getTenantId(), RealtimeEvent.LEAD_UPDATED,
                new LeadChange(lead.getId())));
        events.publishEvent(new RealtimeEvent(lead.getTenantId(), RealtimeEvent.LEAD_RECEIVED,
                new LeadReceived(lead.getId(), conversation.getId())));
    }

    private void handleStatus(WhatsAppChannel channel, Status status) {
        messageRepository.findByExternalId(status.id())
                .filter(message -> message.getTenantId().equals(channel.getTenantId()))
                .ifPresent(message -> {
                    String error = status.errors() == null || status.errors().isEmpty() ? null
                            : status.errors().getFirst().code() + " - " + status.errors().getFirst().title();
                    if (message.applyDeliveryStatus(MessageStatus.fromWhatsApp(status.status()), error)) {
                        events.publishEvent(new RealtimeEvent(channel.getTenantId(), RealtimeEvent.MESSAGE_STATUS,
                                MessageResponse.of(message)));
                        if (message.getStatus() == MessageStatus.FAILED) {
                            notifier.messageFailed(message, null);
                        }
                    }
                });
    }

    /**
     * Lead novo para um contato cujo telefone não está em nenhum lead, sem responsável (visível a toda a equipe).
     * Atenção: para números do Brasil o {@code wa_id} pode vir sem o nono dígito, e o lead existente não é achado.
     */
    private Lead createLead(WhatsAppChannel channel, String waId, String contactName) {
        Lead lead = new Lead(channel.getTenantId(), contactName == null ? "+" + waId : contactName,
                LeadSource.WHATSAPP);
        lead.setPhone(waId);
        return leadRepository.save(lead);
    }

    private static String contactName(List<Contact> contacts, String waId) {
        return nullSafe(contacts).stream()
                .filter(contact -> waId != null && waId.equals(contact.waId()))
                .findFirst()
                .map(contact -> contact.profile() == null ? null : contact.profile().name())
                .orElse(null);
    }

    private static Instant parseTimestamp(String epochSeconds) {
        try {
            return epochSeconds == null ? Instant.now() : Instant.ofEpochSecond(Long.parseLong(epochSeconds));
        } catch (NumberFormatException e) {
            return Instant.now();
        }
    }

    private static <T> List<T> nullSafe(List<T> list) {
        return list == null ? List.of() : list;
    }
}
