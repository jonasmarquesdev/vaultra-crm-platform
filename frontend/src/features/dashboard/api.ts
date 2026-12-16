import { keepPreviousData, useQuery } from "@tanstack/react-query";

import { api } from "@/lib/api-client";
import type { DashboardResponse } from "@/types/api";

/** @param interestId restringe os indicadores aos leads com esse interesse do catálogo (null = todos). */
export function useDashboard(interestId: string | null) {
  return useQuery({
    queryKey: ["dashboard", { interestId }],
    queryFn: ({ signal }) => api<DashboardResponse>("/dashboard", { query: { interestId }, signal }),
    refetchInterval: 60_000,
    placeholderData: keepPreviousData,
  });
}
