import { useQuery } from "@tanstack/react-query";

import { api } from "@/lib/api-client";
import type { DashboardResponse } from "@/types/api";

export function useDashboard() {
  return useQuery({
    queryKey: ["dashboard"],
    queryFn: () => api<DashboardResponse>("/dashboard"),
    refetchInterval: 60_000,
  });
}
