"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";

import {
  Sidebar,
  SidebarContent,
  SidebarFooter,
  SidebarGroup,
  SidebarGroupContent,
  SidebarGroupLabel,
  SidebarHeader,
  SidebarMenu,
  SidebarMenuBadge,
  SidebarMenuButton,
  SidebarMenuItem,
  SidebarRail,
} from "@/components/ui/sidebar";
import { VaultraLogo, VaultraSymbol } from "@/components/brand/vaultra-logo";
import { formatCount } from "@/lib/format";
import { cn } from "@/lib/utils";
import type { MeResponse, NavigationCounts } from "@/types/api";

import { useNavigationCounts } from "../api";
import { mainNavigation, settingsNavigation, type NavCounter, type NavItem } from "../navigation";
import { TenantSwitcher } from "./tenant-switcher";
import { SidebarUserMenu } from "./user-menu";

const MAX_COUNT = 99;

const COUNTER_TONES: Record<NavCounter["tone"], string> = {
  warning: "bg-warning-soft text-warning",
  highlight: "bg-sidebar-primary text-sidebar-primary-foreground",
};

/** Número ao lado do item; com o menu recolhido, um ponto sobre o ícone. O texto para leitor de tela fica no link. */
function NavCounterBadge({ count, tone }: { count: number; tone: NavCounter["tone"] }) {
  return (
    <>
      <SidebarMenuBadge aria-hidden className="px-0">
        <span
          className={cn(
            "flex h-5 min-w-5 items-center justify-center rounded-full px-1.5 font-semibold",
            COUNTER_TONES[tone],
          )}
        >
          {count > MAX_COUNT ? `${MAX_COUNT}+` : count}
        </span>
      </SidebarMenuBadge>
      <span
        aria-hidden
        className={cn(
          "pointer-events-none absolute top-1 right-1 hidden size-2 rounded-full group-data-[collapsible=icon]:block",
          COUNTER_TONES[tone],
        )}
      />
    </>
  );
}

function NavList({ items, pathname, counts }: { items: NavItem[]; pathname: string; counts?: NavigationCounts }) {
  return (
    <SidebarMenu>
      {items.map((item) => {
        const active = pathname === item.href || pathname.startsWith(`${item.href}/`);
        const count = item.counter && counts ? counts[item.counter.key] : 0;
        const countLabel =
          item.counter && count > 0 ? formatCount(count, item.counter.singular, item.counter.plural) : null;
        return (
          <SidebarMenuItem key={item.href}>
            <SidebarMenuButton
              asChild
              isActive={active}
              tooltip={countLabel ? `${item.title}: ${countLabel}` : item.title}
              className="data-active:[&>svg]:text-sidebar-primary"
            >
              <Link href={item.href}>
                <item.icon />
                <span>
                  {item.title}
                  {countLabel && <span className="sr-only">, {countLabel}</span>}
                </span>
              </Link>
            </SidebarMenuButton>
            {item.counter && count > 0 && <NavCounterBadge count={count} tone={item.counter.tone} />}
          </SidebarMenuItem>
        );
      })}
    </SidebarMenu>
  );
}

export function AppSidebar({ me }: { me: MeResponse }) {
  const pathname = usePathname();
  const { data: counts } = useNavigationCounts();
  const isAdmin = me.role === "ADMIN_EMPRESA";
  const main = mainNavigation.filter((item) => !item.adminOnly || isAdmin);
  const settings = settingsNavigation.filter((item) => !item.adminOnly || isAdmin);

  return (
    <Sidebar collapsible="icon">
      <SidebarHeader>
        <SidebarMenu className="gap-2">
          <SidebarMenuItem>
            <SidebarMenuButton size="lg" asChild className="h-10">
              <Link href="/dashboard" aria-label="Vaultra, ir para o Dashboard">
                {/* Recolhida, só o símbolo; aberta, a assinatura (o símbolo já é o V do nome). */}
                <VaultraSymbol variant="bare" className="hidden size-8! group-data-[collapsible=icon]:block" />
                <VaultraLogo tone="negative" className="h-6! w-auto! group-data-[collapsible=icon]:hidden" />
              </Link>
            </SidebarMenuButton>
          </SidebarMenuItem>
          <SidebarMenuItem>
            <TenantSwitcher me={me} />
          </SidebarMenuItem>
        </SidebarMenu>
      </SidebarHeader>
      <SidebarContent>
        <SidebarGroup>
          <SidebarGroupLabel className="text-sidebar-muted-foreground">Comercial</SidebarGroupLabel>
          <SidebarGroupContent>
            <NavList items={main} pathname={pathname} counts={counts} />
          </SidebarGroupContent>
        </SidebarGroup>
        {settings.length > 0 && (
          <SidebarGroup>
            <SidebarGroupLabel className="text-sidebar-muted-foreground">Configurações</SidebarGroupLabel>
            <SidebarGroupContent>
              <NavList items={settings} pathname={pathname} />
            </SidebarGroupContent>
          </SidebarGroup>
        )}
      </SidebarContent>
      <SidebarFooter>
        <SidebarUserMenu me={me} />
      </SidebarFooter>
      <SidebarRail />
    </Sidebar>
  );
}
