import { keepPreviousData, useQuery, type QueryClient } from "@tanstack/react-query";

import { followUpKeys } from "@/features/follow-ups/api";
import { api } from "@/lib/api-client";
import type {
  CustomerSort,
  CustomerSummary,
  FollowUp,
  InteractionRequest,
  Page,
  RetentionSummary,
  TimelineEntry,
} from "@/types/api";

export type CustomerQuery = {
  search?: string;
  interestId?: string;
  /** Só clientes sem contato há mais de N dias. */
  inactiveDays?: number;
  sort: CustomerSort;
  page: number;
  size: number;
};

const TIMELINE_LIMIT = 100;

export const customerKeys = {
  all: ["customers"] as const,
  list: (query: CustomerQuery) => ["customers", "list", query] as const,
  summary: (inactiveDays: number) => ["customers", "summary", { inactiveDays }] as const,
  timeline: (leadId: string) => ["customers", "timeline", leadId] as const,
};

/** Fica sob a chave de follow-ups para ser atualizada junto quando o formulário de tarefas salvar. */
const leadTasksKey = (leadId: string) => [...followUpKeys.all, "lead", leadId] as const;

export function useCustomers(query: CustomerQuery) {
  return useQuery({
    queryKey: customerKeys.list(query),
    queryFn: ({ signal }) => api<Page<CustomerSummary>>("/customers", { query, signal }),
    placeholderData: keepPreviousData,
  });
}

export function useRetentionSummary(inactiveDays: number) {
  return useQuery({
    queryKey: customerKeys.summary(inactiveDays),
    queryFn: ({ signal }) => api<RetentionSummary>("/customers/summary", { query: { inactiveDays }, signal }),
    placeholderData: keepPreviousData,
  });
}

/** Histórico do cliente: interações registradas e mensagens do WhatsApp, mais recentes primeiro. */
export function useTimeline(leadId: string | null) {
  return useQuery({
    queryKey: customerKeys.timeline(leadId ?? ""),
    queryFn: ({ signal }) =>
      api<TimelineEntry[]>(`/leads/${leadId}/timeline`, { query: { limit: TIMELINE_LIMIT }, signal }),
    enabled: leadId !== null,
  });
}

/** Todas as tarefas de acompanhamento do cliente (pendentes e concluídas). */
export function useLeadTasks(leadId: string | null) {
  return useQuery({
    queryKey: leadTasksKey(leadId ?? ""),
    queryFn: ({ signal }) => api<FollowUp[]>("/follow-ups", { query: { filter: "ALL", leadId }, signal }),
    enabled: leadId !== null,
  });
}

export function createInteraction(leadId: string, body: InteractionRequest): Promise<TimelineEntry> {
  return api<TimelineEntry>(`/leads/${leadId}/interactions`, { method: "POST", body });
}

export function deleteInteraction(id: string): Promise<void> {
  return api<void>(`/interactions/${id}`, { method: "DELETE" });
}

/** Indicadores, listagem e histórico dependem de interações e tarefas: tudo é recarregado junto. */
export function invalidateCustomers(queryClient: QueryClient) {
  return Promise.all([
    queryClient.invalidateQueries({ queryKey: customerKeys.all }),
    queryClient.invalidateQueries({ queryKey: followUpKeys.all }),
  ]);
}
