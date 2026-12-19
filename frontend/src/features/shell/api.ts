import { useQuery, useQueryClient } from "@tanstack/react-query";

import { useRealtimeRefresh } from "@/features/realtime/realtime-provider";
import { api } from "@/lib/api-client";
import type { NavigationCounts } from "@/types/api";

const navigationCountsKey = ["navigation", "counts"] as const;
const EVENTS = ["conversation.updated", "follow-up.updated"] as const;

/**
 * Contadores do menu, atualizados em tempo real. A busca periódica cobre o que não gera evento: uma tarefa fica
 * atrasada só pela passagem do tempo.
 */
export function useNavigationCounts() {
  const queryClient = useQueryClient();
  useRealtimeRefresh(EVENTS, () => void queryClient.invalidateQueries({ queryKey: navigationCountsKey }), 400);

  return useQuery({
    queryKey: navigationCountsKey,
    queryFn: ({ signal }) => api<NavigationCounts>("/navigation/counts", { signal }),
    refetchInterval: 60_000,
  });
}
