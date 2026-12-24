import { useQuery } from "@tanstack/react-query";

import { api } from "@/lib/api-client";
import type { CompanyLocation, WhatsAppChannel, WhatsAppChannelRequest } from "@/types/api";

export const settingsKeys = {
  whatsapp: ["settings", "whatsapp"] as const,
};

/** Dados da empresa. A leitura vem do usuário atual (GET /auth/me). */
export function saveCompany(body: CompanyLocation): Promise<CompanyLocation> {
  return api<CompanyLocation>("/settings/company", { method: "PUT", body });
}

/**
 * Exclui a empresa ativa. Ela ainda pode ser restaurada por um prazo, que passa a vir em {@code me.tenant.purgeAt}.
 *
 * @param companyName nome digitado para confirmar
 */
export function deleteCompany(companyName: string): Promise<{ purgeAt: string }> {
  return api<{ purgeAt: string }>("/settings/company/deletion", { method: "POST", body: { companyName } });
}

export function restoreCompany(): Promise<void> {
  return api<void>("/settings/company/deletion", { method: "DELETE" });
}

/** Retorna {@code null} quando a empresa ainda não configurou um número (HTTP 204). */
export function useWhatsAppChannel() {
  return useQuery({
    queryKey: settingsKeys.whatsapp,
    queryFn: async () => (await api<WhatsAppChannel | undefined>("/settings/whatsapp")) ?? null,
  });
}

export function saveWhatsAppChannel(body: WhatsAppChannelRequest): Promise<WhatsAppChannel> {
  return api<WhatsAppChannel>("/settings/whatsapp", { method: "PUT", body });
}
