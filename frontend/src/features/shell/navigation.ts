import {
  CalendarClockIcon,
  CreditCardIcon,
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

export type NavItem = {
  title: string;
  href: string;
  icon: LucideIcon;
  adminOnly?: boolean;
};

export const mainNavigation: NavItem[] = [
  { title: "Dashboard", href: "/dashboard", icon: LayoutDashboardIcon },
  { title: "Leads", href: "/leads", icon: UserRoundSearchIcon },
  { title: "Funil", href: "/funil", icon: KanbanSquareIcon },
  { title: "Clientes", href: "/clientes", icon: HeartHandshakeIcon },
  { title: "Follow-ups", href: "/follow-ups", icon: CalendarClockIcon },
  { title: "Atendimento", href: "/atendimento", icon: MessagesSquareIcon },
  { title: "Equipe", href: "/equipe", icon: UsersIcon, adminOnly: true },
];

export const settingsNavigation: NavItem[] = [
  { title: "Assinatura", href: "/configuracoes/assinatura", icon: CreditCardIcon, adminOnly: true },
  { title: "WhatsApp", href: "/configuracoes/whatsapp", icon: MessageCircleIcon, adminOnly: true },
  { title: "Serviços", href: "/configuracoes/servicos", icon: TagsIcon, adminOnly: true },
];

export function titleForPath(pathname: string): string {
  const item = [...mainNavigation, ...settingsNavigation].find(
    (candidate) => pathname === candidate.href || pathname.startsWith(`${candidate.href}/`),
  );
  return item?.title ?? "Vaultra CRM";
}
