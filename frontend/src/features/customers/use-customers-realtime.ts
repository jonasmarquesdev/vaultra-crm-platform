"use client";

import { useQueryClient } from "@tanstack/react-query";

import { useRealtimeRefresh } from "@/features/realtime/realtime-provider";

import { invalidateCustomers } from "./api";

/**
 * Interações, tarefas e mensagens do WhatsApp mudam o histórico, o último contato e os alertas. Mudanças no lead trazem
 * um cliente novo ou outro responsável.
 */
const EVENTS = ["interaction.updated", "follow-up.updated", "message.created", "lead.updated"] as const;

/**
 * Mantém a tela de clientes atualizada com o que a equipe registra em outras abas e com as mensagens que chegam.
 * Os dados são recarregados pela API, respeitando a visibilidade de cada usuário.
 */
export function useCustomersRealtime() {
  const queryClient = useQueryClient();
  useRealtimeRefresh(EVENTS, () => void invalidateCustomers(queryClient));
}
