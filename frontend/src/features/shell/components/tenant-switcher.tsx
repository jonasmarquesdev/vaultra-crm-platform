"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { ChevronsUpDownIcon, PlusIcon } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";

import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuRadioGroup,
  DropdownMenuRadioItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { meQueryKey, switchTenant } from "@/features/auth/api";
import { CreateTenantDialog } from "@/features/auth/components/create-tenant-dialog";
import { errorMessage } from "@/lib/api-client";
import { initials } from "@/lib/format";
import { roleLabels } from "@/lib/labels";
import { formatCity } from "@/lib/location";
import { hardNavigate } from "@/lib/navigation";
import { cn } from "@/lib/utils";
import type { MeResponse } from "@/types/api";

/** Recolhida, a barra mostra só as iniciais. */
const CARD =
  "flex w-full items-center gap-2.5 rounded-lg border border-sidebar-border bg-sidebar-accent/40 p-2 text-left group-data-[collapsible=icon]:w-8 group-data-[collapsible=icon]:border-transparent group-data-[collapsible=icon]:p-0";

function TenantMark({ name, className }: { name: string; className?: string }) {
  return (
    <span
      aria-hidden
      className={cn("flex size-8 shrink-0 items-center justify-center rounded-lg text-xs font-semibold", className)}
    >
      {initials(name)}
    </span>
  );
}

function CurrentTenant({ name, detail }: { name: string; detail: string | null }) {
  return (
    <>
      <TenantMark name={name} className="bg-sidebar-foreground text-sidebar" />
      <span className="grid min-w-0 flex-1 leading-tight group-data-[collapsible=icon]:hidden">
        <span className="truncate text-sm font-medium">{name}</span>
        {detail && <span className="truncate text-xs text-sidebar-muted-foreground">{detail}</span>}
      </span>
    </>
  );
}

/**
 * Cartão da empresa ativa. Abre a lista de empresas da pessoa, para trocar sem novo login, e o administrador também cria
 * outra por ali. Para quem não tem nenhuma das duas opções, é só o cartão.
 */
export function TenantSwitcher({ me }: { me: MeResponse }) {
  const queryClient = useQueryClient();
  const [creating, setCreating] = useState(false);
  const mutation = useMutation({
    mutationFn: switchTenant,
    // Recarregar descarta o cache e reabre o tempo real: nada da empresa anterior fica na tela.
    onSuccess: () => hardNavigate("/dashboard"),
    onError: async (error) => {
      toast.error(errorMessage(error));
      // A pessoa pode ter saído da empresa desde que a lista foi carregada.
      await queryClient.invalidateQueries({ queryKey: meQueryKey });
    },
  });
  // Continua ocupado depois do sucesso, até a página recarregar.
  const switching = mutation.isPending || mutation.isSuccess;
  const { tenant, tenants } = me;
  const city = formatCity(tenant.city, tenant.state);
  const canCreate = me.role === "ADMIN_EMPRESA";

  if (tenants.length < 2 && !canCreate) {
    return (
      <div className={CARD} title={tenant.name}>
        <CurrentTenant name={tenant.name} detail={city} />
      </div>
    );
  }

  return (
    <>
      <DropdownMenu>
        <DropdownMenuTrigger
          disabled={switching}
          aria-label={`${canCreate ? "Trocar ou criar empresa" : "Trocar de empresa"}, atual: ${tenant.name}`}
          title={tenant.name}
          className={cn(
            CARD,
            "ring-sidebar-ring outline-hidden transition-colors hover:bg-sidebar-accent focus-visible:ring-2 disabled:opacity-50 data-[state=open]:bg-sidebar-accent",
          )}
        >
          <CurrentTenant name={tenant.name} detail={switching ? "Trocando de empresa..." : city} />
          <ChevronsUpDownIcon className="size-4 shrink-0 text-sidebar-muted-foreground group-data-[collapsible=icon]:hidden" />
        </DropdownMenuTrigger>
        <DropdownMenuContent align="start" className="min-w-64">
          <DropdownMenuLabel>Suas empresas</DropdownMenuLabel>
          <DropdownMenuRadioGroup
            value={tenant.id}
            onValueChange={(id) => {
              if (id !== tenant.id) {
                mutation.mutate(id);
              }
            }}
          >
            {tenants.map((option) => (
              <DropdownMenuRadioItem key={option.id} value={option.id} className="gap-2.5 py-1.5">
                <TenantMark name={option.name} className="bg-muted text-foreground" />
                <span className="grid min-w-0 leading-tight">
                  <span className="truncate font-medium">{option.name}</span>
                  <span className="truncate text-xs text-muted-foreground">
                    {[roleLabels[option.role], formatCity(option.city, option.state)].filter(Boolean).join(" · ")}
                  </span>
                </span>
              </DropdownMenuRadioItem>
            ))}
          </DropdownMenuRadioGroup>
          {canCreate && (
            <>
              <DropdownMenuSeparator />
              <DropdownMenuItem onSelect={() => setCreating(true)} className="gap-2.5 py-1.5">
                <span
                  aria-hidden
                  className="flex size-8 shrink-0 items-center justify-center rounded-lg border border-dashed"
                >
                  <PlusIcon />
                </span>
                Criar empresa
              </DropdownMenuItem>
            </>
          )}
        </DropdownMenuContent>
      </DropdownMenu>
      {canCreate && <CreateTenantDialog open={creating} onOpenChange={setCreating} />}
    </>
  );
}
