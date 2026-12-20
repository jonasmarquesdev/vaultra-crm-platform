package com.vaultra.crm.notification;

import com.vaultra.crm.common.web.PageResponse;
import com.vaultra.crm.notification.NotificationDtos.NotificationResponse;
import com.vaultra.crm.notification.NotificationDtos.UnreadCount;
import com.vaultra.crm.security.AuthenticatedUser;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Sempre as notificações de quem está logado: não há como ler as de outra pessoa, nem sendo administrador. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /** Da mais recente para a mais antiga. */
    @GetMapping
    public PageResponse<NotificationResponse> list(AuthenticatedUser user,
                                                   @PageableDefault(size = 20) Pageable pageable) {
        return notificationService.list(user, pageable);
    }

    @GetMapping("/unread-count")
    public UnreadCount unreadCount(AuthenticatedUser user) {
        return new UnreadCount(notificationService.countUnread(user));
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAsRead(AuthenticatedUser user, @PathVariable UUID id) {
        notificationService.markAsRead(user, id);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllAsRead(AuthenticatedUser user) {
        notificationService.markAllAsRead(user);
    }
}
