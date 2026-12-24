"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useState } from "react";
import { toast } from "sonner";

import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from "@/components/ui/card";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Field, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { meQueryKey } from "@/features/auth/api";
import { useSession } from "@/features/auth/session-context";
import { errorMessage } from "@/lib/api-client";

import { deleteCompany } from "../api";

/** O mesmo prazo do backend (Tenant.RETENTION). Depois de excluir, a data exata vem da API. */
const RETENTION_DAYS = 30;

/** Só exclui quem não paga mais: com a assinatura em vigor, o cartão explica o que fazer antes. */
export function CompanyDeletionCard() {
  const [open, setOpen] = useState(false);
  const { name, subscriptionStatus } = useSession().me.tenant;
  const subscribed = subscriptionStatus === "ACTIVE" || subscriptionStatus === "PAST_DUE";

  return (
    <Card className="mt-4 max-w-3xl">
      <CardHeader>
        <CardTitle>Excluir empresa</CardTitle>
        <CardDescription>
          A equipe perde o acesso e o número de WhatsApp é desligado. Por {RETENTION_DAYS} dias, um administrador ainda
          pode restaurar a empresa. Depois, os dados são apagados de vez.
        </CardDescription>
      </CardHeader>
      {subscribed && (
        <CardContent>
          <p className="text-sm">
            Cancele a assinatura antes de excluir. Se o cancelamento já estiver agendado, a exclusão fica disponível
            quando o período pago terminar.
          </p>
        </CardContent>
      )}
      <CardFooter>
        {subscribed ? (
          <Button asChild variant="outline">
            <Link href="/configuracoes/assinatura">Ver assinatura</Link>
          </Button>
        ) : (
          <Button variant="destructive" onClick={() => setOpen(true)}>
            Excluir empresa
          </Button>
        )}
      </CardFooter>
      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent className="sm:max-w-md">
          <DialogHeader>
            <DialogTitle>Excluir {name}?</DialogTitle>
            <DialogDescription>
              Leads, oportunidades, conversas e todo o resto serão apagados em {RETENTION_DAYS} dias. Até lá, dá para
              restaurar, menos o número de WhatsApp, que precisa ser configurado de novo.
            </DialogDescription>
          </DialogHeader>
          <DeleteCompanyForm name={name} onCancel={() => setOpen(false)} />
        </DialogContent>
      </Dialog>
    </Card>
  );
}

/** Separado do diálogo: monta a cada abertura, então o nome sempre é digitado de novo. */
function DeleteCompanyForm({ name, onCancel }: { name: string; onCancel: () => void }) {
  const queryClient = useQueryClient();
  const [typedName, setTypedName] = useState("");
  const confirmed = typedName.trim().toLowerCase() === name.toLowerCase();

  const mutation = useMutation({
    mutationFn: () => deleteCompany(typedName),
    // Com a empresa excluída, o AppShell troca o CRM inteiro pela tela de restauração.
    onSuccess: () => queryClient.invalidateQueries({ queryKey: meQueryKey }),
    onError: (error) => toast.error(errorMessage(error)),
  });

  return (
    <>
      <form
        id="delete-company-form"
        noValidate
        onSubmit={(event) => {
          event.preventDefault();
          if (confirmed) {
            mutation.mutate();
          }
        }}
      >
        <Field>
          <FieldLabel htmlFor="delete-company-name">Para confirmar, digite o nome da empresa: {name}</FieldLabel>
          <Input
            id="delete-company-name"
            autoComplete="off"
            value={typedName}
            onChange={(event) => setTypedName(event.target.value)}
          />
        </Field>
      </form>
      <DialogFooter>
        <Button type="button" variant="outline" onClick={onCancel} disabled={mutation.isPending}>
          Cancelar
        </Button>
        <Button
          type="submit"
          form="delete-company-form"
          variant="destructive"
          disabled={!confirmed || mutation.isPending}
        >
          {mutation.isPending ? "Excluindo..." : "Excluir empresa"}
        </Button>
      </DialogFooter>
    </>
  );
}
