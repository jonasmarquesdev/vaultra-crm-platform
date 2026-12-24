"use client";

import { ChevronsUpDownIcon, DoorOpenIcon, LogOutIcon } from "lucide-react";
import { useState, type ReactNode } from "react";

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
import { LeaveTeamDialog } from "@/features/auth/components/leave-team-dialog";
import { roleLabels } from "@/lib/labels";
import type { MeResponse } from "@/types/api";

type UserMenuProps = { me: MeResponse; side?: "top" | "bottom"; children: ReactNode };

/** Menu do usuário, o mesmo no rodapé da barra lateral e no topo. {@code children} é o botão que o abre. */
function UserMenu({ me, side, children }: UserMenuProps) {
  const [leaving, setLeaving] = useState(false);

  return (
    <>
      <DropdownMenu>
        <DropdownMenuTrigger asChild>{children}</DropdownMenuTrigger>
        <DropdownMenuContent align="end" side={side} className="min-w-56">
          <DropdownMenuLabel className="font-normal">
            <div className="grid text-sm">
              <span className="font-medium">{me.name}</span>
              <span className="text-xs text-muted-foreground">{me.email}</span>
            </div>
          </DropdownMenuLabel>
          <DropdownMenuSeparator />
          <DropdownMenuItem onSelect={() => setLeaving(true)}>
            <DoorOpenIcon />
            Sair desta empresa
          </DropdownMenuItem>
          <DropdownMenuItem onSelect={() => void logout()}>
            <LogOutIcon />
            Sair
          </DropdownMenuItem>
        </DropdownMenuContent>
      </DropdownMenu>
      <LeaveTeamDialog me={me} open={leaving} onOpenChange={setLeaving} />
    </>
  );
}

/** Avatar no canto do topo: em tela estreita, dá acesso ao menu sem abrir a barra lateral. */
export function HeaderUserMenu({ me }: { me: MeResponse }) {
  return (
    <UserMenu me={me}>
      <Button
        variant="ghost"
        size="icon"
        aria-label={`Menu do usuário, ${me.name}`}
        title={me.name}
        className="ml-1 rounded-full"
      >
        <PersonAvatar name={me.name} seed={me.id} />
      </Button>
    </UserMenu>
  );
}

/** No rodapé da barra lateral, com o cargo da pessoa na empresa ou, sem ele, o perfil de acesso. */
export function SidebarUserMenu({ me }: { me: MeResponse }) {
  return (
    <SidebarMenu>
      <SidebarMenuItem>
        <UserMenu me={me} side="top">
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
        </UserMenu>
      </SidebarMenuItem>
    </SidebarMenu>
  );
}
