package com.vaultra.crm.messaging.presence;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public final class PresenceDtos {

    private PresenceDtos() {
    }

    /**
     * @param tabId  sorteado pela tela; separa as abas e os aparelhos da mesma pessoa
     * @param typing há uma resposta sendo escrita
     */
    public record PresenceRequest(@NotBlank @Size(max = 64) String tabId, boolean typing) {
    }

    /** Pessoa da equipe com a conversa aberta na tela. */
    public record ConversationViewer(UUID id, String name, boolean typing) {
    }

    /**
     * @param version cresce a cada lista montada. A resposta e o evento chegam por conexões diferentes, e a tela
     *                descarta a lista que chegar atrasada
     * @param viewers na ordem em que abriram a conversa
     */
    public record ConversationViewers(UUID conversationId, long version, List<ConversationViewer> viewers) {
    }
}
