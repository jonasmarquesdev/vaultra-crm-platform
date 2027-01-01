import { keepPreviousData, useQuery } from "@tanstack/react-query";

import { api } from "@/lib/api-client";
import type { DashboardResponse } from "@/types/api";

import type { PeriodDays } from "./period";

/** @param interestId restringe os indicadores aos leads com esse interesse do catálogo (null = todos). */
export function useDashboard(days: PeriodDays, interestId: string | null) {
  return useQuery({
    queryKey: ["dashboard", { days, interestId }],
    queryFn: ({ signal }) => api<DashboardResponse>("/dashboard", { query: { days, interestId }, signal }),
    refetchInterval: 60_000,
    placeholderData: keepPreviousData,
  });
}
