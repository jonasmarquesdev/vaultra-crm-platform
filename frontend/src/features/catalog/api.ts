import { useQuery } from "@tanstack/react-query";

import { api, request } from "@/lib/api-client";
import type { CatalogItem, CatalogItemRequest, CatalogPreset } from "@/types/api";

export const catalogKeys = {
  all: ["catalog"] as const,
  presets: ["catalog", "presets"] as const,
};

/** Catálogo da empresa (ativos e inativos), na ordem definida pelo administrador. */
export function useCatalog() {
  return useQuery({
    queryKey: catalogKeys.all,
    queryFn: ({ signal }) => api<CatalogItem[]>("/catalog", { signal }),
    staleTime: 5 * 60_000,
  });
}

/** Sugestões da tela de cadastro. Rota pública do BFF: o usuário ainda não tem sessão. */
export function useCatalogPresets() {
  return useQuery({
    queryKey: catalogKeys.presets,
    queryFn: ({ signal }) => request<CatalogPreset[]>("/api/auth/catalog-presets", { signal }),
    staleTime: Infinity,
    retry: 1,
  });
}

export function createCatalogItem(body: CatalogItemRequest): Promise<CatalogItem> {
  return api<CatalogItem>("/catalog", { method: "POST", body });
}

export function updateCatalogItem(id: string, body: CatalogItemRequest): Promise<CatalogItem> {
  return api<CatalogItem>(`/catalog/${id}`, { method: "PUT", body });
}

/** Envia todos os ids na nova ordem. */
export function reorderCatalog(ids: string[]): Promise<CatalogItem[]> {
  return api<CatalogItem[]>("/catalog/order", { method: "PUT", body: { ids } });
}
