"use client";

import { useSession } from "@/features/auth/session-context";
import { useLead } from "@/features/leads/api";
import { formatCity } from "@/lib/location";
import type { ConversationSummary } from "@/types/api";

/** "Lead · Consórcio · Recife, PE". Aparece só para quem pode ver o lead: a conversa é de todos, o cadastro não. */
export function ConversationLead({ conversation }: { conversation: ConversationSummary }) {
  const { me, isAdmin } = useSession();
  const { assignee } = conversation;
  // Conversa e lead têm sempre o mesmo responsável. Pedir o lead de um colega só traria "não encontrado".
  const visible = isAdmin || assignee === null || assignee.id === me.id;
  const leadId = visible ? (conversation.lead?.id ?? null) : null;
  const { data: lead } = useLead(leadId);

  if (!leadId) {
    return null;
  }
  const description =
    lead &&
    [lead.status === "CUSTOMER" ? "Cliente" : "Lead", lead.interest?.name, formatCity(lead.city, lead.state)]
      .filter(Boolean)
      .join(" · ");
  // Altura reservada, para o topo não pular quando o lead chega. No celular, o espaço vai para as mensagens.
  return (
    <p className="hidden h-4 truncate text-xs text-muted-foreground @sm:block" title={description}>
      {description}
    </p>
  );
}
