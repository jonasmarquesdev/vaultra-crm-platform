"use client";

import { useQueryClient } from "@tanstack/react-query";

import { useRealtimeRefresh } from "@/features/realtime/realtime-provider";

import { leadKeys } from "./api";

const UPDATED = ["lead.updated"] as const;

/**
 * Recarrega os leads que estão na tela quando alguém da empresa muda um deles. Fica no AppShell, e não na tela de
 * Leads, para que a lista já esteja atualizada quando alguém chega nela.
 */
export function useLeadsRealtime() {
  const queryClient = useQueryClient();

  useRealtimeRefresh(UPDATED, () => void queryClient.invalidateQueries({ queryKey: leadKeys.all }));
}
