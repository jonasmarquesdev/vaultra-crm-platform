import { useQuery } from "@tanstack/react-query";

import { api } from "@/lib/api-client";
import type { WhatsAppChannel, WhatsAppChannelRequest } from "@/types/api";

export const settingsKeys = {
  whatsapp: ["settings", "whatsapp"] as const,
};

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
