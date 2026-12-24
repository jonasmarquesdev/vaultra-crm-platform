"use client";

import { useMutation } from "@tanstack/react-query";
import { LogOutIcon, PlusIcon } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";

import { VaultraLogo } from "@/components/brand/vaultra-logo";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { logout, switchTenant } from "@/features/auth/api";
import { CreateTenantDialog } from "@/features/auth/components/create-tenant-dialog";
import { useSessionSync } from "@/features/auth/session-sync";
import { restoreCompany } from "@/features/settings/api";
import { errorMessage } from "@/lib/api-client";
import { formatDate } from "@/lib/format";
import { hardNavigate } from "@/lib/navigation";
import type { MeResponse } from "@/types/api";

/**
 * No lugar do CRM enquanto a empresa ativa está excluída. Só os administradores chegam aqui: a API não deixa os outros
 * entrarem nela.
 */
export function DeletedTenantScreen({ me }: { me: MeResponse }) {
  useSessionSync(me);
  const [creating, setCreating] = useState(false);
  const others = me.tenants.filter((tenant) => tenant.id !== me.tenant.id);

  const reload = {
    onSuccess: () => hardNavigate("/dashboard"),
    onError: (error: Error) => {
      toast.error(errorMessage(error));
    },
  };
  const restoring = useMutation({ mutationFn: restoreCompany, ...reload });
  const switching = useMutation({ mutationFn: switchTenant, ...reload });
  // Continua ocupado depois do sucesso, até a página recarregar.
  const busy = [restoring, switching].some((mutation) => mutation.isPending || mutation.isSuccess);

  return (
    <main className="flex min-h-svh flex-col items-center justify-center gap-8 bg-brand p-6">
      <VaultraLogo tone="negative" className="h-10" />
      <Card className="w-full max-w-md">
        <CardHeader>
          <CardTitle className="text-xl">{me.tenant.name} foi excluída</CardTitle>
          <CardDescription>
            Os dados serão apagados em {formatDate(me.tenant.purgeAt)}. Até lá, você pode restaurar a empresa: a equipe
            volta a ter acesso, e o número de WhatsApp precisa ser configurado de novo.
          </CardDescription>
        </CardHeader>
        <CardContent className="grid gap-2">
          <Button onClick={() => restoring.mutate()} disabled={busy}>
            {restoring.isPending ? "Restaurando..." : "Restaurar empresa"}
          </Button>
          {others.map((tenant) => (
            <Button key={tenant.id} variant="outline" onClick={() => switching.mutate(tenant.id)} disabled={busy}>
              <span className="truncate">
                Ir para {tenant.name}
                {tenant.purgeAt && " (excluída)"}
              </span>
            </Button>
          ))}
          <Button variant="outline" onClick={() => setCreating(true)} disabled={busy}>
            <PlusIcon />
            Criar empresa
          </Button>
          <Button variant="ghost" onClick={() => void logout()} disabled={busy}>
            <LogOutIcon />
            Sair
          </Button>
        </CardContent>
      </Card>
      <CreateTenantDialog open={creating} onOpenChange={setCreating} />
    </main>
  );
}
