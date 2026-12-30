package com.vaultra.crm.messaging.presence;

import com.vaultra.crm.messaging.presence.PresenceBoard.Room;
import com.vaultra.crm.messaging.presence.PresenceBoard.Tab;
import com.vaultra.crm.messaging.presence.PresenceDtos.ConversationViewer;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PresenceBoardTest {

    private static final Instant NOW = Instant.parse("2026-12-19T12:00:00Z");

    private final PresenceBoard board = new PresenceBoard();
    private final UUID tenant = UUID.randomUUID();
    private final UUID ana = UUID.randomUUID();
    private final UUID bruno = UUID.randomUUID();
    private final Room room = new Room(tenant, UUID.randomUUID());
    private final Room otherRoom = new Room(tenant, UUID.randomUUID());

    @Test
    void soAvisaQuandoAlgoMuda() {
        assertThat(board.enter(tab(ana, "1"), room, "Ana", false, NOW)).containsExactly(room);
        assertThat(board.enter(tab(ana, "1"), room, "Ana", false, NOW.plusSeconds(20))).isEmpty();
        assertThat(board.enter(tab(ana, "1"), room, "Ana", true, NOW.plusSeconds(21))).containsExactly(room);
        assertThat(board.viewers(room).viewers()).containsExactly(new ConversationViewer(ana, "Ana", true));
    }

    @Test
    void abaQueTrocaDeConversaSaiDaAnterior() {
        board.enter(tab(ana, "1"), room, "Ana", true, NOW);

        assertThat(board.enter(tab(ana, "1"), otherRoom, "Ana", false, NOW)).containsExactly(room, otherRoom);

        assertThat(board.viewers(room).viewers()).isEmpty();
        assertThat(board.viewers(otherRoom).viewers()).containsExactly(new ConversationViewer(ana, "Ana", false));
        // O aviso de saída da conversa anterior pode chegar depois da entrada na nova.
        assertThat(board.leave(tab(ana, "1"), room)).isFalse();
        assertThat(board.viewers(otherRoom).viewers()).hasSize(1);
    }

    @Test
    void pessoaComVariasAbasApareceUmaVez() {
        board.enter(tab(ana, "1"), room, "Ana", false, NOW);
        board.enter(tab(bruno, "1"), room, "Bruno", false, NOW);
        board.enter(tab(ana, "2"), room, "Ana", true, NOW);

        assertThat(board.viewers(room).viewers()).containsExactly(
                new ConversationViewer(ana, "Ana", true), new ConversationViewer(bruno, "Bruno", false));

        assertThat(board.leave(tab(ana, "2"), room)).isTrue();
        assertThat(board.viewers(room).viewers()).extracting(ConversationViewer::name).containsExactly("Ana", "Bruno");
    }

    @Test
    void esqueceSoAsAbasSemAviso() {
        board.enter(tab(ana, "1"), room, "Ana", true, NOW);
        board.enter(tab(bruno, "1"), room, "Bruno", false, NOW);
        board.enter(tab(bruno, "1"), room, "Bruno", false, NOW.plusSeconds(40));

        assertThat(board.expire(NOW.plusSeconds(10))).containsExactly(room);
        assertThat(board.viewers(room).viewers()).containsExactly(new ConversationViewer(bruno, "Bruno", false));
        assertThat(board.expire(NOW.plusSeconds(10))).isEmpty();
    }

    @Test
    void aVersaoSempreCresce() {
        long first = board.viewers(room).version();

        assertThat(board.viewers(otherRoom).version()).isGreaterThan(first);
    }

    private Tab tab(UUID user, String id) {
        return new Tab(tenant, user, id);
    }
}
