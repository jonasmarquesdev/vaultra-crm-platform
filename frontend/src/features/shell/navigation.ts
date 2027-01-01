import {
  Building2Icon,
  CalendarClockIcon,
  CreditCardIcon,
  GlobeIcon,
  HeartHandshakeIcon,
  KanbanSquareIcon,
  LayoutDashboardIcon,
  MessageCircleIcon,
  MessagesSquareIcon,
  TagsIcon,
  UsersIcon,
  UserRoundSearchIcon,
  type LucideIcon,
} from "lucide-react";

import type { NavigationCounts } from "@/types/api";

/** Contador ao lado do item: "warning" para o que passou do prazo, "highlight" para o que espera resposta. */
export type NavCounter = {
  key: keyof NavigationCounts;
  tone: "warning" | "highlight";
  singular: string;
  plural: string;
};

export type NavItem = {
  title: string;
  href: string;
  icon: LucideIcon;
  adminOnly?: boolean;
  counter?: NavCounter;
};

export const mainNavigation: NavItem[] = [
  { title: "Dashboard", href: "/dashboard", icon: LayoutDashboardIcon },
  { title: "Leads", href: "/leads", icon: UserRoundSearchIcon },
  { title: "Funil", href: "/funil", icon: KanbanSquareIcon },
  { title: "Clientes", href: "/clientes", icon: HeartHandshakeIcon },
  {
    title: "Follow-ups",
    href: "/follow-ups",
    icon: CalendarClockIcon,
    counter: { key: "overdueFollowUps", tone: "warning", singular: "tarefa atrasada", plural: "tarefas atrasadas" },
  },
  {
    title: "Atendimento",
    href: "/atendimento",
    icon: MessagesSquareIcon,
    counter: {
      key: "unreadConversations",
      tone: "highlight",
      singular: "conversa não lida",
      plural: "conversas não lidas",
    },
  },
  { title: "Equipe", href: "/equipe", icon: UsersIcon, adminOnly: true },
];

export const settingsNavigation: NavItem[] = [
  { title: "Empresa", href: "/configuracoes/empresa", icon: Building2Icon, adminOnly: true },
  { title: "Assinatura", href: "/configuracoes/assinatura", icon: CreditCardIcon, adminOnly: true },
  { title: "WhatsApp", href: "/configuracoes/whatsapp", icon: MessageCircleIcon, adminOnly: true },
  { title: "Formulário do site", href: "/configuracoes/site", icon: GlobeIcon, adminOnly: true },
  { title: "Serviços", href: "/configuracoes/servicos", icon: TagsIcon, adminOnly: true },
];

export function titleForPath(pathname: string): string {
  const item = [...mainNavigation, ...settingsNavigation].find(
    (candidate) => pathname === candidate.href || pathname.startsWith(`${candidate.href}/`),
  );
  return item?.title ?? "Vaultra CRM";
}
