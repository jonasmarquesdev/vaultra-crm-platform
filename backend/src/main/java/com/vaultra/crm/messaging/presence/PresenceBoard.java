package com.vaultra.crm.messaging.presence;

import com.vaultra.crm.messaging.presence.PresenceDtos.ConversationViewer;
import com.vaultra.crm.messaging.presence.PresenceDtos.ConversationViewers;

import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Qual conversa está aberta em cada aba do navegador. Uma aba mostra uma conversa por vez; a pessoa pode ter várias.
 * Fica só em memória, com a mesma limitação do {@code RealtimeHub}: uma única instância da API.
 */
class PresenceBoard {

    record Tab(UUID tenantId, UUID userId, String tabId) {
    }

    record Room(UUID tenantId, UUID conversationId) {
    }

    private record Viewing(Room room, String name, boolean typing, Instant seenAt) {
    }

    private final Map<Tab, Viewing> viewingByTab = new LinkedHashMap<>();
    /** Parte do relógio para continuar crescendo depois que a API reinicia. */
    private long version = System.currentTimeMillis();

    /** Nome de quem já está na conversa por esta aba; vazio se ela acabou de ser aberta. */
    synchronized Optional<String> nameIn(Tab tab, Room room) {
        return Optional.ofNullable(viewingByTab.get(tab))
                .filter(viewing -> viewing.room().equals(room))
                .map(Viewing::name);
    }

    /** @return as conversas em que algo mudou: a aberta e, se a aba estava em outra, a que ela deixou */
    synchronized Set<Room> enter(Tab tab, Room room, String name, boolean typing, Instant now) {
        Viewing before = viewingByTab.get(tab);
        boolean stayed = before != null && before.room().equals(room);
        if (!stayed) {
            viewingByTab.remove(tab); // para entrar no fim da ordem de chegada
        }
        viewingByTab.put(tab, new Viewing(room, name, typing, now));

        Set<Room> changed = new LinkedHashSet<>();
        if (before != null && !stayed) {
            changed.add(before.room());
        }
        if (!stayed || before.typing() != typing) {
            changed.add(room);
        }
        return changed;
    }

    /** @return falso se a aba já tinha saído ou ido para outra conversa */
    synchronized boolean leave(Tab tab, Room room) {
        return nameIn(tab, room).isPresent() && viewingByTab.remove(tab) != null;
    }

    /** Esquece as abas sem aviso desde {@code limit}. Devolve as conversas que elas mostravam. */
    synchronized Set<Room> expire(Instant limit) {
        Set<Room> changed = new LinkedHashSet<>();
        Iterator<Viewing> all = viewingByTab.values().iterator();
        while (all.hasNext()) {
            Viewing viewing = all.next();
            if (viewing.seenAt().isBefore(limit)) {
                all.remove();
                changed.add(viewing.room());
            }
        }
        return changed;
    }

    /** Cada pessoa aparece uma vez, mesmo com a conversa em várias abas. */
    synchronized ConversationViewers viewers(Room room) {
        Map<UUID, ConversationViewer> people = new LinkedHashMap<>();
        viewingByTab.forEach((tab, viewing) -> {
            if (viewing.room().equals(room)) {
                people.merge(tab.userId(), new ConversationViewer(tab.userId(), viewing.name(), viewing.typing()),
                        (first, second) -> first.typing() ? first : second);
            }
        });
        return new ConversationViewers(room.conversationId(), ++version, List.copyOf(people.values()));
    }
}
