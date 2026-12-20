import { useQuery } from "@tanstack/react-query";

import { api } from "@/lib/api-client";
import type { Deal, DealRequest, Stage } from "@/types/api";

export const pipelineKeys = {
  stages: ["pipeline", "stages"] as const,
  deals: (ownerId: string | null) => ["deals", { ownerId }] as const,
  allDeals: ["deals"] as const,
};

export function useStages() {
  return useQuery({
    queryKey: pipelineKeys.stages,
    queryFn: () => api<Stage[]>("/pipeline/stages"),
    staleTime: 10 * 60_000,
  });
}

export function useDeals(ownerId: string | null) {
  return useQuery({
    queryKey: pipelineKeys.deals(ownerId),
    queryFn: ({ signal }) => api<Deal[]>("/deals", { query: { ownerId }, signal }),
  });
}

export function useDeal(id: string | null) {
  return useQuery({
    queryKey: ["deals", "detail", id] as const,
    queryFn: ({ signal }) => api<Deal>(`/deals/${id}`, { signal }),
    enabled: id !== null,
  });
}

export function createDeal(body: DealRequest): Promise<Deal> {
  return api<Deal>("/deals", { method: "POST", body });
}

export function updateDeal(id: string, body: DealRequest): Promise<Deal> {
  return api<Deal>(`/deals/${id}`, { method: "PUT", body });
}

export function moveDeal(id: string, stageId: string): Promise<Deal> {
  return api<Deal>(`/deals/${id}/stage`, { method: "PATCH", body: { stageId } });
}

export function deleteDeal(id: string): Promise<void> {
  return api<void>(`/deals/${id}`, { method: "DELETE" });
}
