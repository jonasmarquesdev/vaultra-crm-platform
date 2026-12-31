"use client";

import { useMutation } from "@tanstack/react-query";
import { MessageCircleIcon, PencilIcon } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import type { ReactNode } from "react";
import { toast } from "sonner";

import { PhoneNumber } from "@/components/phone-number";
import { Button } from "@/components/ui/button";
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from "@/components/ui/sheet";
import { Skeleton } from "@/components/ui/skeleton";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { startConversation } from "@/features/inbox/api";
import { useLead } from "@/features/leads/api";
import { errorMessage } from "@/lib/api-client";
import { formatCurrency } from "@/lib/format";
import { clientTypeLabels, leadTimeframeLabels } from "@/lib/labels";
import { formatCity } from "@/lib/location";
import type { Lead, LeadRef } from "@/types/api";

import { CustomerTasks } from "./customer-tasks";
import { CustomerTimeline } from "./customer-timeline";

function Detail({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="min-w-0">
      <dt className="text-xs text-muted-foreground">{label}</dt>
      <dd className="truncate text-sm">{children}</dd>
    </div>
  );
}

function CustomerDetails({ lead }: { lead: Lead }) {
  return (
    <div className="space-y-3">
      <dl className="grid grid-cols-2 gap-x-4 gap-y-3">
        <Detail label="Telefone">
          <PhoneNumber key={lead.id} value={lead.phone} />
        </Detail>
        <Detail label="E-mail">{lead.email ?? "—"}</Detail>
        <Detail label={lead.clientType === "PJ" ? "Ramo" : "Profissão"}>{lead.occupation ?? "—"}</Detail>
        <Detail label="Cidade">{formatCity(lead.city, lead.state) ?? "—"}</Detail>
        <Detail label="Responsável">{lead.owner?.name ?? "Sem responsável"}</Detail>
        <Detail label="Tipo de cliente">{lead.clientType ? clientTypeLabels[lead.clientType] : "—"}</Detail>
        <Detail label="Patrimônio / valor estimado">
          {lead.estimatedValue !== null ? formatCurrency(lead.estimatedValue) : "—"}
        </Detail>
        <Detail label="Prazo">{lead.timeframe ? leadTimeframeLabels[lead.timeframe] : "—"}</Detail>
      </dl>
      {lead.notes && (
        <div>
          <p className="text-xs text-muted-foreground">Observações</p>
          <p className="line-clamp-4 text-sm whitespace-pre-wrap wrap-break-word">{lead.notes}</p>
        </div>
      )}
    </div>
  );
}

type CustomerDetailSheetProps = {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  /** Continua definido após fechar, para o conteúdo não sumir na animação. Deve vir de estado (referência estável). */
  customer: LeadRef | null;
};

export function CustomerDetailSheet({ open, onOpenChange, customer }: CustomerDetailSheetProps) {
  const router = useRouter();
  const { data: lead } = useLead(customer?.id ?? null);

  const conversationMutation = useMutation({
    mutationFn: (leadId: string) => startConversation(leadId),
    onSuccess: (conversation) => router.push(`/atendimento?c=${conversation.id}`),
    onError: (error) => toast.error(errorMessage(error)),
  });

  const subtitle = lead?.interest ? `Interesse: ${lead.interest.name}` : "Cliente";

  return (
    <Sheet open={open && customer !== null} onOpenChange={onOpenChange}>
      <SheetContent className="overflow-y-auto data-[side=right]:w-full data-[side=right]:sm:max-w-xl">
        {customer && (
          <>
            <SheetHeader>
              <SheetTitle>{customer.name}</SheetTitle>
              <SheetDescription>{subtitle}</SheetDescription>
            </SheetHeader>
            <div className="space-y-6 px-4 pb-6">
              {lead ? <CustomerDetails lead={lead} /> : <Skeleton className="h-28 w-full" />}
              <div className="flex flex-wrap gap-2">
                <Button
                  variant="outline"
                  size="sm"
                  disabled={!lead?.phone || conversationMutation.isPending}
                  onClick={() => conversationMutation.mutate(customer.id)}
                >
                  <MessageCircleIcon />
                  Abrir conversa
                </Button>
                <Button variant="outline" size="sm" asChild>
                  <Link href={`/leads?lead=${customer.id}`}>
                    <PencilIcon />
                    Editar cadastro
                  </Link>
                </Button>
              </div>
              <Tabs defaultValue="history" key={customer.id}>
                <TabsList>
                  <TabsTrigger value="history">Histórico</TabsTrigger>
                  <TabsTrigger value="tasks">Tarefas</TabsTrigger>
                </TabsList>
                <TabsContent value="history" className="pt-2">
                  <CustomerTimeline leadId={customer.id} />
                </TabsContent>
                <TabsContent value="tasks" className="pt-2">
                  <CustomerTasks customer={customer} />
                </TabsContent>
              </Tabs>
            </div>
          </>
        )}
      </SheetContent>
    </Sheet>
  );
}
