"use client";

import { useQueryClient } from "@tanstack/react-query";
import { useEffect } from "react";

import { invalidateCustomers } from "./api";

const STREAM_URL = "/api/backend/realtime/stream";
/** Interações, tarefas e mensagens do WhatsApp mudam o histórico, o último contato e os alertas. */
const EVENTS = ["interaction.updated", "follow-up.updated", "message.created"] as const;
/** Agrupa rajadas de eventos (ex.: várias mensagens seguidas) num único recarregamento. */
const DEBOUNCE_MS = 800;

/**
 * Mantém a tela de clientes atualizada com o que a equipe registra em outras abas e com as mensagens que chegam.
 * Os eventos trazem só ids: os dados são recarregados pela API, respeitando a visibilidade de cada usuário.
 */
export function useCustomersRealtime() {
  const queryClient = useQueryClient();

  useEffect(() => {
    const source = new EventSource(STREAM_URL);
    let timer: ReturnType<typeof setTimeout> | undefined;

    const schedule = () => {
      clearTimeout(timer);
      timer = setTimeout(() => void invalidateCustomers(queryClient), DEBOUNCE_MS);
    };

    EVENTS.forEach((name) => source.addEventListener(name, schedule));

    return () => {
      clearTimeout(timer);
      source.close();
    };
  }, [queryClient]);
}
