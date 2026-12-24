"use client";

import { useMutation } from "@tanstack/react-query";
import { toast } from "sonner";

import { ConfirmDialog } from "@/components/confirm-dialog";
import { errorMessage } from "@/lib/api-client";
import { hardNavigate } from "@/lib/navigation";
import type { MeResponse } from "@/types/api";

import { leaveTeam } from "../api";

type LeaveTeamDialogProps = { me: MeResponse; open: boolean; onOpenChange: (open: boolean) => void };

export function LeaveTeamDialog({ me, open, onOpenChange }: LeaveTeamDialogProps) {
  const isOnlyTenant = me.tenants.length < 2;
  const mutation = useMutation({
    mutationFn: leaveTeam,
    // Como na troca: recarrega na próxima empresa ou no login, sem nada da anterior na tela.
    onSuccess: (next) => hardNavigate(next ? "/dashboard" : "/login"),
    onError: (error) => toast.error(errorMessage(error)),
  });

  return (
    <ConfirmDialog
      open={open}
      onOpenChange={onOpenChange}
      title={`Sair de ${me.tenant.name}?`}
      description={
        <>
          Você perde o acesso a esta empresa, e só um administrador dela pode incluir você de novo. Seus leads,
          oportunidades e tarefas continuam lá, no seu nome, e os administradores serão avisados da sua saída.
          {isOnlyTenant &&
            " Você não participa de outra empresa: para voltar a usar o Vaultra, cadastre uma com este e-mail e a senha que já usa."}
        </>
      }
      confirmLabel="Sair da empresa"
      // Continua ocupado depois do sucesso, até a página recarregar.
      pending={mutation.isPending || mutation.isSuccess}
      onConfirm={() => mutation.mutate()}
    />
  );
}
