"use client";

import { useCallback, useEffect, useRef, useState } from "react";

import { useSession } from "@/features/auth/session-context";
import { useRealtimeEvent } from "@/features/realtime/realtime-provider";
import type { ConversationViewers } from "@/types/api";

import { announcePresence, leaveConversation } from "./api";

/** A API esquece a aba que fica 50 s sem avisar (PresenceService). */
const ANNOUNCE_INTERVAL_MS = 20_000;
/** Sem digitar por este tempo, a pessoa deixa de aparecer como "digitando". */
const TYPING_IDLE_MS = 4_000;
const PRESENCE_EVENTS = ["conversation.presence"] as const;

/** A resposta e o evento chegam por conexões diferentes: vale a lista mais nova. */
const newest = (incoming: ConversationViewers) => (current: ConversationViewers | null) =>
  current && current.version > incoming.version ? current : incoming;

/**
 * Avisa a equipe que a conversa está aberta nesta aba e devolve os colegas que também estão nela. Com a aba escondida,
 * os avisos param e a pessoa sai sozinha em menos de um minuto: "na conversa" é quem está com ela à vista.
 */
export function useConversationPresence(conversationId: string | null) {
  const { me } = useSession();
  const [presence, setPresence] = useState<ConversationViewers | null>(null);
  const typing = useRef(false);
  const idleTimer = useRef<ReturnType<typeof setTimeout>>(undefined);

  const announce = useCallback((id: string) => {
    announcePresence(id, typing.current).then(
      (incoming) => setPresence(newest(incoming)),
      () => undefined, // a presença é só um apoio: nada a mostrar, e o próximo aviso tenta de novo
    );
  }, []);

  useRealtimeEvent(PRESENCE_EVENTS, (incoming) => {
    // Com outra conversa aberta em outra aba, os eventos das duas chegam aqui.
    if (incoming.conversationId === conversationId) {
      setPresence(newest(incoming));
    }
  });

  useEffect(() => {
    if (!conversationId) {
      return;
    }
    const announceIfVisible = () => {
      if (document.visibilityState === "visible") {
        announce(conversationId);
      }
    };
    const leave = () => leaveConversation(conversationId);

    announceIfVisible();
    const timer = setInterval(announceIfVisible, ANNOUNCE_INTERVAL_MS);
    document.addEventListener("visibilitychange", announceIfVisible);
    window.addEventListener("pagehide", leave);
    return () => {
      clearInterval(timer);
      clearTimeout(idleTimer.current);
      document.removeEventListener("visibilitychange", announceIfVisible);
      window.removeEventListener("pagehide", leave);
      typing.current = false;
      leave();
    };
  }, [conversationId, announce]);

  const changeTyping = (next: boolean) => {
    clearTimeout(idleTimer.current);
    if (next) {
      idleTimer.current = setTimeout(() => changeTyping(false), TYPING_IDLE_MS);
    }
    if (conversationId && typing.current !== next) {
      typing.current = next;
      announce(conversationId);
    }
  };

  const viewers = presence?.conversationId === conversationId ? presence.viewers : [];
  return { colleagues: viewers.filter((viewer) => viewer.id !== me.id), onTypingChange: changeTyping };
}
