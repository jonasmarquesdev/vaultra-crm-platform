import type { ConversationFilter } from "@/types/api";

export const DEFAULT_TAB: ConversationFilter = "OPEN";

export const CONVERSATION_TABS: {
  value: ConversationFilter;
  label: string;
  empty: { title: string; description: string };
}[] = [
  {
    value: "OPEN",
    label: "Abertas",
    empty: {
      title: "Nenhuma conversa aberta",
      description: "As mensagens recebidas no WhatsApp da empresa aparecem aqui.",
    },
  },
  {
    value: "MINE",
    label: "Minhas",
    empty: {
      title: "Nenhuma conversa com você",
      description: "Ao responder primeiro, você fica responsável pela conversa e ela aparece aqui.",
    },
  },
  {
    value: "CLOSED",
    label: "Resolvidas",
    empty: {
      title: "Nenhuma conversa resolvida",
      description: "As conversas encerradas ficam aqui e voltam para Abertas se chegar mensagem nova.",
    },
  },
];
