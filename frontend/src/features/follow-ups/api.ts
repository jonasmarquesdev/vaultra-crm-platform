import { useQuery } from "@tanstack/react-query";

import { api } from "@/lib/api-client";
import type { FollowUp, FollowUpFilter, FollowUpRequest } from "@/types/api";

export const followUpKeys = {
  all: ["follow-ups"] as const,
  list: (filter: FollowUpFilter, assigneeId: string | null) => ["follow-ups", filter, { assigneeId }] as const,
};

export function useFollowUps(filter: FollowUpFilter, assigneeId: string | null) {
  return useQuery({
    queryKey: followUpKeys.list(filter, assigneeId),
    queryFn: ({ signal }) => api<FollowUp[]>("/follow-ups", { query: { filter, assigneeId }, signal }),
  });
}

export function createFollowUp(body: FollowUpRequest): Promise<FollowUp> {
  return api<FollowUp>("/follow-ups", { method: "POST", body });
}

export function updateFollowUp(id: string, body: FollowUpRequest): Promise<FollowUp> {
  return api<FollowUp>(`/follow-ups/${id}`, { method: "PUT", body });
}

export function completeFollowUp(id: string): Promise<FollowUp> {
  return api<FollowUp>(`/follow-ups/${id}/complete`, { method: "PATCH" });
}

export function reopenFollowUp(id: string): Promise<FollowUp> {
  return api<FollowUp>(`/follow-ups/${id}/reopen`, { method: "PATCH" });
}

export function deleteFollowUp(id: string): Promise<void> {
  return api<void>(`/follow-ups/${id}`, { method: "DELETE" });
}
