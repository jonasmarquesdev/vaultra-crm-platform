package com.vaultra.crm.messaging;

import com.vaultra.crm.common.domain.TenantScopedEntity;
import com.vaultra.crm.lead.Lead;
import com.vaultra.crm.messaging.MessageEnums.ConversationStatus;
import com.vaultra.crm.messaging.whatsapp.WhatsAppChannel;
import com.vaultra.crm.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicUpdate;

import java.time.Instant;
import java.util.UUID;

/**
 * Conversa com um contato do WhatsApp (uma por contato e empresa), vinculada ao lead correspondente.
 * <p>
 * O {@link DynamicUpdate} grava só as colunas alteradas: a mensagem que chega no mesmo instante em que alguém assume a
 * conversa não desfaz o responsável.
 */
@Entity
@DynamicUpdate
@Table(name = "conversations")
public class Conversation extends TenantScopedEntity {

    private static final int PREVIEW_LENGTH = 255;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "channel_id")
    private WhatsAppChannel channel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lead_id")
    private Lead lead;

    /**
     * Responsável pela conversa; nulo até alguém responder. Enquanto há lead, é a mesma pessoa responsável por ele (ver
     * {@code ConversationService.followLeadOwner}).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id")
    private User assignee;

    @Column(name = "contact_wa_id", nullable = false, length = 32)
    private String contactWaId;

    @Column(name = "contact_name", length = 160)
    private String contactName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ConversationStatus status = ConversationStatus.OPEN;

    @Column(name = "last_message_at")
    private Instant lastMessageAt;

    /** Última mensagem recebida do contato: define a janela de 24h para texto livre. */
    @Column(name = "last_inbound_at")
    private Instant lastInboundAt;

    @Column(name = "last_message_preview", length = PREVIEW_LENGTH)
    private String lastMessagePreview;

    @Column(name = "unread_count", nullable = false)
    private int unreadCount;

    protected Conversation() {
    }

    public Conversation(UUID tenantId, WhatsAppChannel channel, String contactWaId, String contactName, Lead lead) {
        super(tenantId);
        this.channel = channel;
        this.contactWaId = contactWaId;
        this.contactName = contactName;
        this.lead = lead;
        this.assignee = lead == null ? null : lead.getOwner();
    }

    public void registerInbound(String preview, Instant at) {
        registerMessage(preview, at);
        lastInboundAt = at;
        unreadCount++;
    }

    public void registerOutbound(String preview, Instant at) {
        registerMessage(preview, at);
    }

    public void markAsRead() {
        unreadCount = 0;
    }

    public boolean isWithinCustomerServiceWindow(Instant now) {
        return lastInboundAt != null && lastInboundAt.isAfter(now.minusSeconds(24 * 60 * 60));
    }

    /** Mensagem do contato ou da equipe: as duas reabrem a conversa encerrada. */
    private void registerMessage(String preview, Instant at) {
        status = ConversationStatus.OPEN;
        if (lastMessageAt == null || !at.isBefore(lastMessageAt)) {
            lastMessageAt = at;
            lastMessagePreview = preview == null ? null
                    : preview.length() > PREVIEW_LENGTH ? preview.substring(0, PREVIEW_LENGTH) : preview;
        }
    }

    public WhatsAppChannel getChannel() {
        return channel;
    }

    public Lead getLead() {
        return lead;
    }

    public User getAssignee() {
        return assignee;
    }

    public void setAssignee(User assignee) {
        this.assignee = assignee;
    }

    public String getContactWaId() {
        return contactWaId;
    }

    public String getContactName() {
        return contactName;
    }

    public void setContactName(String contactName) {
        this.contactName = contactName;
    }

    public ConversationStatus getStatus() {
        return status;
    }

    public void setStatus(ConversationStatus status) {
        this.status = status;
    }

    public Instant getLastMessageAt() {
        return lastMessageAt;
    }

    public Instant getLastInboundAt() {
        return lastInboundAt;
    }

    public String getLastMessagePreview() {
        return lastMessagePreview;
    }

    public int getUnreadCount() {
        return unreadCount;
    }
}
