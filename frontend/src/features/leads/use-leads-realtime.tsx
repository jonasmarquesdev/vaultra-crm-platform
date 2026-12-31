"use client";

import { useQueryClient } from "@tanstack/react-query";
import { UserRoundPlusIcon } from "lucide-react";
import { useRouter } from "next/navigation";
import { toast } from "sonner";

import { useSession } from "@/features/auth/session-context";
import { useRealtimeEvent, useRealtimeRefresh } from "@/features/realtime/realtime-provider";

import { getLead, leadKeys } from "./api";

/** Interações e mensagens mudam o último contato. */
const UPDATED = ["lead.updated", "interaction.updated", "message.created"] as const;
const RECEIVED = ["lead.received"] as const;

/**
 * Recarrega os leads que estão na tela quando alguém da empresa muda um deles, e avisa do lead que chegou pelo
 * WhatsApp. Fica no AppShell, e não na tela de Leads, porque o aviso vale em qualquer tela e para que a lista já
 * esteja atualizada quando alguém chega nela.
 */
export function useLeadsRealtime() {
  const router = useRouter();
  const queryClient = useQueryClient();
  const { isAdmin } = useSession();

  useRealtimeRefresh(UPDATED, () => void queryClient.invalidateQueries({ queryKey: leadKeys.all }));

  useRealtimeEvent(RECEIVED, async ({ id, conversationId }) => {
    // O administrador já recebe este aviso pelo sino.
    if (isAdmin) {
      return;
    }
    // Sem resposta, não há o que avisar: um colega pode já ter ficado com o lead, que aí deixa de ser visível.
    const lead = await getLead(id).catch(() => null);
    if (!lead) {
      return;
    }
    toast("Novo lead cadastrado", {
      id: `lead-${id}`,
      description: `${lead.name} · via WhatsApp`,
      icon: <UserRoundPlusIcon className="size-4" />,
      action: { label: "Ver", onClick: () => router.push(`/atendimento?c=${conversationId}`) },
    });
  });
}
