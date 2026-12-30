package com.vaultra.crm.realtime;

import com.vaultra.crm.security.AuthenticatedUser;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/realtime")
public class RealtimeController {

    private final RealtimeHub hub;

    public RealtimeController(RealtimeHub hub) {
        this.hub = hub;
    }

    /**
     * Stream SSE com eventos da empresa ({@code message.created}, {@code conversation.updated},
     * {@code lead.updated}...; a lista está em {@link RealtimeEvent}) e os endereçados só a quem está conectado
     * ({@code notification.created}, {@code conversation.presence}).
     * O cliente se reconecta automaticamente quando a conexão expira.
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(AuthenticatedUser user) {
        return hub.subscribe(user);
    }
}
