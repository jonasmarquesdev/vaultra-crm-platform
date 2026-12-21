package com.vaultra.crm.notification;

import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.common.web.PageResponse;
import com.vaultra.crm.notification.NotificationDtos.NotificationResponse;
import com.vaultra.crm.realtime.RealtimeEvent;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.user.MembershipRepository;
import com.vaultra.crm.user.Role;
import com.vaultra.crm.user.User;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Notificações do sino. Os módulos chamam os métodos {@code notify...} dentro da própria transação: a notificação só
 * existe se o fato for gravado, e chega por SSE ao destinatário depois do commit.
 * <p>
 * Quem causou o fato ({@code actorId}, nulo em webhooks e tarefas agendadas) nunca é avisado da própria ação.
 */
@Service
public class NotificationService {

    private static final Duration RETENTION = Duration.ofDays(90);

    private final NotificationRepository notificationRepository;
    private final MembershipRepository membershipRepository;
    private final ApplicationEventPublisher events;

    public NotificationService(NotificationRepository notificationRepository, MembershipRepository membershipRepository,
                               ApplicationEventPublisher events) {
        this.notificationRepository = notificationRepository;
        this.membershipRepository = membershipRepository;
        this.events = events;
    }

    // ---------------------------------------------------------------- gerar

    /** Avisa o responsável. Sem responsável, ou com ele fora da equipe, avisa os administradores. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void notifyOwner(UUID tenantId, User owner, UUID actorId, NotificationContent content) {
        if (owner != null && membershipRepository.existsByTenantIdAndUserIdAndActiveTrue(tenantId, owner.getId())) {
            send(tenantId, owner.getId(), actorId, content);
        } else {
            notifyAdmins(tenantId, actorId, content);
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void notifyAdmins(UUID tenantId, UUID actorId, NotificationContent content) {
        membershipRepository.findAllByTenantIdAndRoleAndActiveTrue(tenantId, Role.ADMIN_EMPRESA)
                .forEach(admin -> send(tenantId, admin.getUser().getId(), actorId, content));
    }

    private void send(UUID tenantId, UUID recipientId, UUID actorId, NotificationContent content) {
        if (recipientId.equals(actorId)) {
            return;
        }
        Notification notification = notificationRepository.save(new Notification(tenantId, recipientId, content));
        events.publishEvent(RealtimeEvent.toUser(tenantId, recipientId, RealtimeEvent.NOTIFICATION_CREATED,
                NotificationResponse.of(notification)));
    }

    // ---------------------------------------------------------------- ler

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(AuthenticatedUser user, Pageable pageable) {
        return PageResponse.of(notificationRepository.findByTenantIdAndRecipientIdOrderByOccurredAtDescIdAsc(
                user.tenantId(), user.userId(), pageable), NotificationResponse::of);
    }

    @Transactional(readOnly = true)
    public long countUnread(AuthenticatedUser user) {
        return notificationRepository.countByTenantIdAndRecipientIdAndReadAtIsNull(user.tenantId(), user.userId());
    }

    @Transactional
    public void markAsRead(AuthenticatedUser user, UUID notificationId) {
        notificationRepository.findByIdAndTenantIdAndRecipientId(notificationId, user.tenantId(), user.userId())
                .orElseThrow(() -> new NotFoundException("Notificação"))
                .markAsRead(Instant.now());
        publishRead(user);
    }

    @Transactional
    public void markAllAsRead(AuthenticatedUser user) {
        notificationRepository.markAllAsRead(user.tenantId(), user.userId(), Instant.now());
        publishRead(user);
    }

    /** Apaga o ponto do sino nas outras abas e aparelhos da mesma pessoa. */
    private void publishRead(AuthenticatedUser user) {
        events.publishEvent(RealtimeEvent.toUser(user.tenantId(), user.userId(), RealtimeEvent.NOTIFICATION_READ,
                Map.of()));
    }

    /** Remove diariamente as notificações com mais de 90 dias, lidas ou não, de todas as empresas. */
    @Scheduled(cron = "0 35 3 * * *")
    @Transactional
    public void purgeOld() {
        notificationRepository.purgeCreatedBefore(Instant.now().minus(RETENTION));
    }
}
