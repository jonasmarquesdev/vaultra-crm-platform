import {
  CalendarClockIcon,
  CreditCardIcon,
  MessageCircleWarningIcon,
  MessagesSquareIcon,
  TrophyIcon,
  UserRoundCheckIcon,
  UserRoundMinusIcon,
  UserRoundPlusIcon,
  type LucideIcon,
} from "lucide-react";

import { formatCurrency } from "@/lib/format";
import type { AppNotification, NotificationType } from "@/types/api";

type Style = { title: string; icon: LucideIcon; className: string };

const STYLES: Record<NotificationType, Style> = {
  LEAD_CREATED: { title: "Novo lead cadastrado", icon: UserRoundPlusIcon, className: "bg-info-soft text-info" },
  LEAD_ASSIGNED: {
    title: "Um lead foi atribuído a você",
    icon: UserRoundCheckIcon,
    className: "bg-info-soft text-info",
  },
  FOLLOW_UP_DUE: {
    title: "Chegou o prazo da tarefa",
    icon: CalendarClockIcon,
    className: "bg-warning-soft text-warning",
  },
  CONVERSATION_STARTED: { title: "Nova conversa", icon: MessagesSquareIcon, className: "bg-info-soft text-info" },
  CONVERSATION_ASSIGNED: {
    title: "Uma conversa foi atribuída a você",
    icon: UserRoundCheckIcon,
    className: "bg-info-soft text-info",
  },
  MESSAGE_FAILED: {
    title: "Mensagem não enviada",
    icon: MessageCircleWarningIcon,
    className: "bg-destructive/10 text-destructive",
  },
  DEAL_WON: { title: "Negócio ganho", icon: TrophyIcon, className: "bg-success-soft text-success" },
  PAYMENT_FAILED: {
    title: "Pagamento da assinatura recusado",
    icon: CreditCardIcon,
    className: "bg-destructive/10 text-destructive",
  },
  MEMBER_LEFT: {
    title: "Uma pessoa saiu da equipe",
    icon: UserRoundMinusIcon,
    className: "bg-warning-soft text-warning",
  },
};

function describe({ type, subject, detail, amount, conversationId }: AppNotification): string {
  if (type === "PAYMENT_FAILED") {
    return "Atualize a forma de pagamento para manter o acesso.";
  }
  if (type === "MEMBER_LEFT") {
    return `${subject}. Veja se há leads, oportunidades ou tarefas para reatribuir.`;
  }
  if (type === "LEAD_CREATED" && conversationId !== null) {
    return [subject, "via WhatsApp", detail].filter(Boolean).join(" · ");
  }
  return [subject, detail, amount === null ? null : formatCurrency(amount)].filter(Boolean).join(" · ");
}

/** Tela que a notificação abre. */
function hrefFor({ type, leadId, dealId, conversationId }: AppNotification): string {
  switch (type) {
    case "FOLLOW_UP_DUE":
      // A tarefa avisada acabou de vencer, então está na aba de atrasadas.
      return "/follow-ups?filter=OVERDUE";
    case "DEAL_WON":
      return `/funil?deal=${dealId}`;
    case "PAYMENT_FAILED":
      return "/configuracoes/assinatura";
    case "MEMBER_LEFT":
      return "/equipe";
    default:
      return conversationId ? `/atendimento?c=${conversationId}` : `/leads?lead=${leadId}`;
  }
}

/** Texto, ícone e destino de uma notificação, iguais na lista do sino e no aviso rápido. */
export function presentNotification(notification: AppNotification) {
  return {
    ...STYLES[notification.type],
    description: describe(notification),
    href: hrefFor(notification),
  };
}
