import { useQuery } from "@tanstack/react-query";

import { api } from "@/lib/api-client";
import type { CityState, SiteForm, SiteFormRequest, WhatsAppChannel, WhatsAppChannelRequest } from "@/types/api";

export const settingsKeys = {
  whatsapp: ["settings", "whatsapp"] as const,
  siteForm: ["settings", "site-form"] as const,
};

/** Dados da empresa. A leitura vem do usuário atual (GET /auth/me). */
export function saveCompany(body: CityState): Promise<CityState> {
  return api<CityState>("/settings/company", { method: "PUT", body });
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

/** Retorna {@code null} enquanto a empresa não criar o formulário (HTTP 204). */
export function useSiteForm() {
  return useQuery({
    queryKey: settingsKeys.siteForm,
    queryFn: async () => (await api<SiteForm | undefined>("/settings/site-form")) ?? null,
  });
}

export function saveSiteForm(body: SiteFormRequest): Promise<SiteForm> {
  return api<SiteForm>("/settings/site-form", { method: "PUT", body });
}

/** O código que está no site para de funcionar até ser trocado pelo novo. */
export function renewSiteFormKey(): Promise<SiteForm> {
  return api<SiteForm>("/settings/site-form/key", { method: "POST" });
}
