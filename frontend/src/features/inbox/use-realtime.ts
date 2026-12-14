"use client";

import { useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";

import type { ConversationSummary, Message } from "@/types/api";

import { upsertConversation, upsertMessage } from "./api";

export type RealtimeStatus = "connecting" | "open" | "closed";

const STREAM_URL = "/api/backend/realtime/stream";

function parse<T>(event: MessageEvent<string>): T | null {
  try {
    return JSON.parse(event.data) as T;
  } catch {
    return null;
  }
}

/**
 * Conecta ao stream SSE da empresa (via BFF, mesmo domínio, cookies enviados automaticamente) e aplica os
 * eventos no cache do React Query. O EventSource reconecta sozinho quando a conexão cai.
 */
export function useRealtime(): RealtimeStatus {
  const queryClient = useQueryClient();
  const [status, setStatus] = useState<RealtimeStatus>("connecting");

  useEffect(() => {
    const source = new EventSource(STREAM_URL);

    const onMessage = (event: MessageEvent<string>) => {
      const message = parse<Message>(event);
      if (message) {
        upsertMessage(queryClient, message);
      }
    };
    const onConversation = (event: MessageEvent<string>) => {
      const conversation = parse<ConversationSummary>(event);
      if (conversation) {
        upsertConversation(queryClient, conversation);
      }
    };

    source.addEventListener("ready", () => setStatus("open"));
    source.addEventListener("message.created", onMessage);
    source.addEventListener("message.status", onMessage);
    source.addEventListener("conversation.updated", onConversation);
    source.onopen = () => setStatus("open");
    source.onerror = () => setStatus(source.readyState === EventSource.CLOSED ? "closed" : "connecting");

    return () => {
      source.close();
    };
  }, [queryClient]);

  return status;
}
