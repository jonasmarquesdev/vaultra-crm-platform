"use client";

import { AlertTriangleIcon } from "lucide-react";
import Link from "next/link";

import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import type { MeResponse } from "@/types/api";

const MESSAGES = {
  INCOMPLETE: {
    title: "Assinatura ainda não ativada",
    description: "Conclua a assinatura para liberar o uso do CRM pela equipe.",
  },
  PAST_DUE: {
    title: "Pagamento pendente",
    description: "Não conseguimos cobrar a última fatura. Atualize a forma de pagamento para evitar o bloqueio.",
  },
  CANCELED: {
    title: "Assinatura cancelada",
    description: "O acesso ao CRM está bloqueado até que uma nova assinatura seja feita.",
  },
} as const;

export function SubscriptionBanner({ me }: { me: MeResponse }) {
  const status = me.tenant.subscriptionStatus;
  if (status === "ACTIVE") {
    return null;
  }
  const message = MESSAGES[status];
  const isAdmin = me.role === "ADMIN_EMPRESA";

  return (
    <Alert variant={status === "PAST_DUE" ? "warning" : "destructive"} className="mb-4">
      <AlertTriangleIcon />
      <AlertTitle>{message.title}</AlertTitle>
      <AlertDescription className="flex flex-wrap items-center justify-between gap-2">
        <span>
          {message.description}
          {!isAdmin && " Fale com o administrador da sua empresa."}
        </span>
        {isAdmin && (
          <Button asChild size="sm" variant="outline">
            <Link href="/configuracoes/assinatura">Ver assinatura</Link>
          </Button>
        )}
      </AlertDescription>
    </Alert>
  );
}
