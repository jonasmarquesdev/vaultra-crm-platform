import { keepPreviousData, useQuery } from "@tanstack/react-query";

import { api } from "@/lib/api-client";
import type { Lead, LeadRequest, LeadSource, LeadStatus, LeadSummary, Page } from "@/types/api";

export type LeadQuery = {
  search?: string;
  /** Se a busca também procura no nome do interesse. */
  searchInterest?: boolean;
  status?: LeadStatus;
  source?: LeadSource;
  ownerId?: string;
  interestId?: string;
  page: number;
  size: number;
  /** Formato Spring: "campo,asc|desc". */
  sort?: string;
};

export const leadKeys = {
  all: ["leads"] as const,
  list: (query: LeadQuery) => ["leads", "list", query] as const,
  summary: ["leads", "summary"] as const,
  search: (term: string) => ["leads", "search", term] as const,
};

export function useLeads(query: LeadQuery) {
  return useQuery({
    queryKey: leadKeys.list(query),
    queryFn: ({ signal }) => api<Page<Lead>>("/leads", { query, signal }),
    placeholderData: keepPreviousData,
  });
}

/** Totais dos leads que a pessoa vê, sem os filtros da lista. */
export function useLeadSummary() {
  return useQuery({
    queryKey: leadKeys.summary,
    queryFn: ({ signal }) => api<LeadSummary>("/leads/summary", { signal }),
  });
}

/** Busca curta usada em comboboxes (vincular lead a oportunidade/follow-up). */
export function useLeadSearch(term: string, enabled = true) {
  return useQuery({
    queryKey: leadKeys.search(term),
    queryFn: ({ signal }) =>
      api<Page<Lead>>("/leads", { query: { search: term, size: 10, sort: "name,asc" }, signal }),
    enabled,
    placeholderData: keepPreviousData,
  });
}

export function useLead(id: string | null) {
  return useQuery({
    queryKey: ["leads", "detail", id] as const,
    queryFn: ({ signal }) => getLead(id!, signal),
    enabled: id !== null,
  });
}

export function getLead(id: string, signal?: AbortSignal): Promise<Lead> {
  return api<Lead>(`/leads/${id}`, { signal });
}

export function createLead(body: LeadRequest): Promise<Lead> {
  return api<Lead>("/leads", { method: "POST", body });
}

export function updateLead(id: string, body: LeadRequest): Promise<Lead> {
  return api<Lead>(`/leads/${id}`, { method: "PUT", body });
}

export function deleteLead(id: string): Promise<void> {
  return api<void>(`/leads/${id}`, { method: "DELETE" });
}
