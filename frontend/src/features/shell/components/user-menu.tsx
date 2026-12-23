"use client";

import { ChevronsUpDownIcon, LogOutIcon } from "lucide-react";
import type { ComponentProps } from "react";

import { PersonAvatar } from "@/components/person-avatar";
import { Button } from "@/components/ui/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { SidebarMenu, SidebarMenuButton, SidebarMenuItem } from "@/components/ui/sidebar";
import { logout } from "@/features/auth/api";
import { roleLabels } from "@/lib/labels";
import type { MeResponse } from "@/types/api";

/** Menu do usuário, o mesmo no rodapé da barra lateral e no topo. */
function UserMenuContent({ me, ...props }: { me: MeResponse } & ComponentProps<typeof DropdownMenuContent>) {
  return (
    <DropdownMenuContent align="end" className="min-w-56" {...props}>
      <DropdownMenuLabel className="font-normal">
        <div className="grid text-sm">
          <span className="font-medium">{me.name}</span>
          <span className="text-xs text-muted-foreground">{me.email}</span>
        </div>
      </DropdownMenuLabel>
      <DropdownMenuSeparator />
      <DropdownMenuItem onSelect={() => void logout()}>
        <LogOutIcon />
        Sair
      </DropdownMenuItem>
    </DropdownMenuContent>
  );
}

/** Avatar no canto do topo: em tela estreita, dá acesso ao menu sem abrir a barra lateral. */
export function HeaderUserMenu({ me }: { me: MeResponse }) {
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button
          variant="ghost"
          size="icon"
          aria-label={`Menu do usuário, ${me.name}`}
          title={me.name}
          className="ml-1 rounded-full"
        >
          <PersonAvatar name={me.name} seed={me.id} />
        </Button>
      </DropdownMenuTrigger>
      <UserMenuContent me={me} />
    </DropdownMenu>
  );
}

/** No rodapé da barra lateral, com o cargo da pessoa na empresa ou, sem ele, o perfil de acesso. */
export function SidebarUserMenu({ me }: { me: MeResponse }) {
  return (
    <SidebarMenu>
      <SidebarMenuItem>
        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <SidebarMenuButton size="lg" className="data-[state=open]:bg-sidebar-accent">
              <PersonAvatar
                name={me.name}
                seed={me.id}
                fallbackClassName="bg-sidebar-accent text-sidebar-accent-foreground"
              />
              <span className="grid flex-1 text-left text-sm leading-tight">
                <span className="truncate font-medium">{me.name}</span>
                <span className="truncate text-xs text-sidebar-muted-foreground">
                  {me.jobTitle ?? roleLabels[me.role]}
                </span>
              </span>
              <ChevronsUpDownIcon className="ml-auto size-4 text-sidebar-muted-foreground" />
            </SidebarMenuButton>
          </DropdownMenuTrigger>
          <UserMenuContent me={me} side="top" />
        </DropdownMenu>
      </SidebarMenuItem>
    </SidebarMenu>
  );
}
