"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { CreditCardIcon, ExternalLinkIcon, RefreshCwIcon } from "lucide-react";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useEffect } from "react";
import { toast } from "sonner";

import { PageHeader } from "@/components/page-header";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from "@/components/ui/card";
import { Progress } from "@/components/ui/progress";
import { Skeleton } from "@/components/ui/skeleton";
import { meQueryKey } from "@/features/auth/api";
import { useSession } from "@/features/auth/session-context";
import { errorMessage } from "@/lib/api-client";
import { formatDate } from "@/lib/format";
import { subscriptionStatusLabels } from "@/lib/labels";
import type { SubscriptionStatus } from "@/types/api";

import { billingKeys, openBillingPortal, startCheckout, useSubscription } from "../api";

const STATUS_VARIANT: Record<SubscriptionStatus, "default" | "secondary" | "destructive" | "outline"> = {
  ACTIVE: "default",
  PAST_DUE: "destructive",
  INCOMPLETE: "secondary",
  CANCELED: "destructive",
};

const RETURN_MESSAGES: Record<string, { type: "success" | "info"; text: string }> = {
  sucesso: {
    type: "success",
    text: "Pagamento concluído! A ativação é confirmada pelo Stripe em alguns segundos.",
  },
  cancelado: { type: "info", text: "Checkout cancelado. Nenhuma cobrança foi feita." },
  novo: { type: "info", text: "Conta criada! Ative a assinatura para liberar o CRM para a equipe." },
};

export function SubscriptionView() {
  const { me, isAdmin } = useSession();
  const queryClient = useQueryClient();
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const returnStatus = searchParams.get("status");
  const { data, isPending, isFetching, refetch } = useSubscription();

  // O banner do shell lê o status de /auth/me (em cache); se a assinatura mudou, recarrega a sessão.
  const sessionStatus = me.tenant.subscriptionStatus;
  useEffect(() => {
    if (data && data.status !== sessionStatus) {
      void queryClient.invalidateQueries({ queryKey: meQueryKey });
    }
  }, [data, sessionStatus, queryClient]);

  // Mensagem ao voltar do Stripe Checkout; o status real chega por webhook, então recarregamos em seguida.
  useEffect(() => {
    if (!returnStatus) {
      return;
    }
    const message = RETURN_MESSAGES[returnStatus];
    if (message) {
      toast[message.type](message.text, { id: `billing-${returnStatus}` });
    }
    router.replace(pathname, { scroll: false });
    if (returnStatus === "sucesso") {
      const timer = setTimeout(() => {
        void queryClient.invalidateQueries({ queryKey: billingKeys.subscription });
        void queryClient.invalidateQueries({ queryKey: meQueryKey });
      }, 3000);
      return () => clearTimeout(timer);
    }
  }, [returnStatus, router, pathname, queryClient]);

  const redirect = useMutation({
    mutationFn: (target: "checkout" | "portal") => (target === "checkout" ? startCheckout() : openBillingPortal()),
    onSuccess: ({ url }) => {
      window.location.href = url;
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  const canSubscribe = data && (data.status === "INCOMPLETE" || data.status === "CANCELED");

  return (
    <>
      <PageHeader
        title="Assinatura"
        description="Plano por assento: cada usuário ativo da equipe ocupa um assento."
        actions={
          <Button variant="outline" size="sm" onClick={() => void refetch()} disabled={isFetching}>
            <RefreshCwIcon className={isFetching ? "animate-spin" : undefined} />
            Atualizar
          </Button>
        }
      />
      {isPending || !data ? (
        <Skeleton className="h-56 w-full max-w-2xl rounded-xl" />
      ) : (
        <Card className="max-w-2xl">
          <CardHeader>
            <div className="flex items-center justify-between gap-2">
              <CardTitle className="flex items-center gap-2">
                <CreditCardIcon className="size-5" />
                Situação da assinatura
              </CardTitle>
              <Badge variant={STATUS_VARIANT[data.status]}>{subscriptionStatusLabels[data.status]}</Badge>
            </div>
            <CardDescription>
              {data.currentPeriodEnd
                ? `Período atual até ${formatDate(data.currentPeriodEnd)}.`
                : "Cobrança mensal recorrente via Stripe."}
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-2">
            <div className="flex items-center justify-between text-sm">
              <span>Assentos em uso</span>
              <span className="font-medium tabular-nums">
                {data.seatsUsed} / {data.seatLimit}
              </span>
            </div>
            <Progress value={Math.min(100, (data.seatsUsed / Math.max(data.seatLimit, 1)) * 100)} />
          </CardContent>
          <CardFooter className="flex flex-wrap gap-2">
            {!isAdmin ? (
              <p className="text-sm text-muted-foreground">
                Somente o administrador da empresa pode alterar a assinatura.
              </p>
            ) : (
              <>
                {canSubscribe && (
                  <Button onClick={() => redirect.mutate("checkout")} disabled={redirect.isPending}>
                    Assinar agora
                    <ExternalLinkIcon />
                  </Button>
                )}
                {data.hasBillingAccount && (
                  <Button
                    variant={canSubscribe ? "outline" : "default"}
                    onClick={() => redirect.mutate("portal")}
                    disabled={redirect.isPending}
                  >
                    Gerenciar pagamento e assentos
                    <ExternalLinkIcon />
                  </Button>
                )}
              </>
            )}
          </CardFooter>
        </Card>
      )}
    </>
  );
}
