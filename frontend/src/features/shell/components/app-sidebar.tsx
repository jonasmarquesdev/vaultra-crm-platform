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
  SidebarMenuButton,
  SidebarMenuItem,
  SidebarRail,
} from "@/components/ui/sidebar";
import { VaultraSymbol, VaultraWordmark } from "@/components/brand/vaultra-logo";
import type { MeResponse } from "@/types/api";

import { mainNavigation, settingsNavigation, type NavItem } from "../navigation";
import { UserMenu } from "./user-menu";

function NavList({ items, pathname }: { items: NavItem[]; pathname: string }) {
  return (
    <SidebarMenu>
      {items.map((item) => {
        const active = pathname === item.href || pathname.startsWith(`${item.href}/`);
        return (
          <SidebarMenuItem key={item.href}>
            <SidebarMenuButton
              asChild
              isActive={active}
              tooltip={item.title}
              className="data-active:[&>svg]:text-sidebar-primary"
            >
              <Link href={item.href}>
                <item.icon />
                <span>{item.title}</span>
              </Link>
            </SidebarMenuButton>
          </SidebarMenuItem>
        );
      })}
    </SidebarMenu>
  );
}

export function AppSidebar({ me }: { me: MeResponse }) {
  const pathname = usePathname();
  const isAdmin = me.role === "ADMIN_EMPRESA";
  const main = mainNavigation.filter((item) => !item.adminOnly || isAdmin);
  const settings = settingsNavigation.filter((item) => !item.adminOnly || isAdmin);

  return (
    <Sidebar collapsible="icon">
      <SidebarHeader>
        <SidebarMenu>
          <SidebarMenuItem>
            <SidebarMenuButton size="lg" asChild>
              <Link href="/dashboard" aria-label={`Vaultra, ${me.tenant.name}`}>
                <VaultraSymbol variant="bare" className="size-8!" />
                <span className="grid flex-1 gap-1 text-left leading-tight">
                  <VaultraWordmark tone="negative" className="h-4! w-auto! justify-self-start" />
                  <span className="truncate text-xs text-sidebar-muted-foreground">{me.tenant.name}</span>
                </span>
              </Link>
            </SidebarMenuButton>
          </SidebarMenuItem>
        </SidebarMenu>
      </SidebarHeader>
      <SidebarContent>
        <SidebarGroup>
          <SidebarGroupLabel className="text-sidebar-muted-foreground">Comercial</SidebarGroupLabel>
          <SidebarGroupContent>
            <NavList items={main} pathname={pathname} />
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
        <UserMenu me={me} />
      </SidebarFooter>
      <SidebarRail />
    </Sidebar>
  );
}
