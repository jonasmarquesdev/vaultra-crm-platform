"use client";

import { useQueryClient } from "@tanstack/react-query";

import { useRealtimeEvent } from "@/features/realtime/realtime-provider";

import { invalidateInbox, upsertConversation, upsertMessage } from "./api";

const MESSAGE_EVENTS = ["message.created", "message.status"] as const;
const CONVERSATION_EVENTS = ["conversation.updated"] as const;

/**
 * Aplica mensagens e conversas recebidas em tempo real no cache do React Query. Fica no AppShell, e não na tela de
 * Atendimento, para que a caixa já esteja atualizada quando alguém chega nela pelo contador do menu.
 */
export function useInboxRealtime() {
  const queryClient = useQueryClient();

  useRealtimeEvent(MESSAGE_EVENTS, (message) => upsertMessage(queryClient, message));
  useRealtimeEvent(
    CONVERSATION_EVENTS,
    (conversation) => upsertConversation(queryClient, conversation),
    () => void invalidateInbox(queryClient),
  );
}
