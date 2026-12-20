import { keepPreviousData, useQuery } from "@tanstack/react-query";

import { api } from "@/lib/api-client";
import type { SearchResponse } from "@/types/api";

export const MIN_SEARCH_LENGTH = 2;

/** Busca global. Só consulta a API a partir de {@link MIN_SEARCH_LENGTH} caracteres. */
export function useGlobalSearch(term: string) {
  return useQuery({
    queryKey: ["search", term] as const,
    queryFn: ({ signal }) => api<SearchResponse>("/search", { query: { q: term }, signal }),
    enabled: term.length >= MIN_SEARCH_LENGTH,
    placeholderData: keepPreviousData,
    staleTime: 10_000,
  });
}
