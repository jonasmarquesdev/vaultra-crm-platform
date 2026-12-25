"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import {
  HeadsetIcon,
  HistoryIcon,
  MailIcon,
  MessageCircleIcon,
  PhoneIcon,
  StickyNoteIcon,
  Trash2Icon,
  UsersIcon,
  type LucideIcon,
} from "lucide-react";
import { useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { toast } from "sonner";

import { ConfirmDialog } from "@/components/confirm-dialog";
import { Button } from "@/components/ui/button";
import { Field, FieldError, FieldGroup, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { Textarea } from "@/components/ui/textarea";
import { useSession } from "@/features/auth/session-context";
import { errorMessage } from "@/lib/api-client";
import { formatDateTime, isoToLocalDateTime } from "@/lib/format";
import { applyServerErrors } from "@/lib/forms";
import { interactionTypeLabels, interactionTypes, messageTypeLabels } from "@/lib/labels";
import { cn } from "@/lib/utils";
import type { InteractionType, TimelineEntry } from "@/types/api";

import { createInteraction, deleteInteraction, invalidateCustomers, useTimeline } from "../api";
import { emptyInteraction, interactionFormSchema, toInteractionRequest, type InteractionFormValues } from "../schemas";

type EntryStyle = { icon: LucideIcon; className: string };

/** Verde para WhatsApp, azul para os outros contatos com o cliente e ouro para o que a equipe anotou ou atendeu. */
const STYLES: Record<InteractionType, EntryStyle> = {
  MEETING: { icon: UsersIcon, className: "bg-info-soft text-info" },
  CALL: { icon: PhoneIcon, className: "bg-info-soft text-info" },
  WHATSAPP: { icon: MessageCircleIcon, className: "bg-success-soft text-success" },
  EMAIL: { icon: MailIcon, className: "bg-info-soft text-info" },
  NOTE: { icon: StickyNoteIcon, className: "bg-warning-soft text-warning" },
  SUPPORT: { icon: HeadsetIcon, className: "bg-warning-soft text-warning" },
};

const SERVER_FIELDS = ["type", "summary", "occurredAt"] as const;

function entryTitle(entry: TimelineEntry): string {
  if (entry.source === "WHATSAPP") {
    return entry.direction === "INBOUND" ? "WhatsApp · mensagem recebida" : "WhatsApp · mensagem enviada";
  }
  return entry.type ? interactionTypeLabels[entry.type] : "Interação";
}

function entryText(entry: TimelineEntry): string {
  if (entry.summary) {
    return entry.summary;
  }
  return entry.messageType ? `[${messageTypeLabels[entry.messageType]}]` : "";
}

/** Histórico do cliente: registro de interações pela equipe e mensagens do WhatsApp, mais recentes primeiro. */
export function CustomerTimeline({ leadId }: { leadId: string }) {
  const { me, isAdmin } = useSession();
  const queryClient = useQueryClient();
  const { data: entries, isPending } = useTimeline(leadId);
  const [deleting, setDeleting] = useState<TimelineEntry | null>(null);

  const form = useForm<InteractionFormValues>({
    resolver: zodResolver(interactionFormSchema),
    defaultValues: emptyInteraction(),
  });

  const createMutation = useMutation({
    mutationFn: (values: InteractionFormValues) => createInteraction(leadId, toInteractionRequest(values)),
    onSuccess: async () => {
      toast.success("Interação registrada");
      form.reset(emptyInteraction());
      await invalidateCustomers(queryClient);
    },
    onError: (error) => {
      if (!applyServerErrors(error, form.setError, SERVER_FIELDS)) {
        toast.error(errorMessage(error));
      }
    },
  });

  const removeMutation = useMutation({
    mutationFn: (entry: TimelineEntry) => deleteInteraction(entry.id),
    onSuccess: async () => {
      toast.success("Interação excluída");
      setDeleting(null);
      await invalidateCustomers(queryClient);
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  const canDelete = (entry: TimelineEntry) =>
    entry.source === "INTERACTION" && (isAdmin || entry.author?.id === me.id);

  return (
    <div className="space-y-6">
      <form
        noValidate
        className="rounded-xl border p-4"
        onSubmit={form.handleSubmit((values) => createMutation.mutate(values))}
      >
        <FieldGroup className="gap-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <Controller
              control={form.control}
              name="type"
              render={({ field }) => (
                <Field>
                  <FieldLabel htmlFor="interaction-type">Tipo</FieldLabel>
                  <Select value={field.value} onValueChange={field.onChange}>
                    <SelectTrigger id="interaction-type" className="w-full">
                      <SelectValue />
                    </SelectTrigger>
                    <SelectContent>
                      {interactionTypes.map((type) => (
                        <SelectItem key={type} value={type}>
                          {interactionTypeLabels[type]}
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                </Field>
              )}
            />
            <Controller
              control={form.control}
              name="occurredAt"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="interaction-date">Quando</FieldLabel>
                  <Input
                    {...field}
                    id="interaction-date"
                    type="datetime-local"
                    max={isoToLocalDateTime(new Date().toISOString())}
                    aria-invalid={fieldState.invalid}
                  />
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
          </div>
          <Controller
            control={form.control}
            name="summary"
            render={({ field, fieldState }) => (
              <Field data-invalid={fieldState.invalid}>
                <FieldLabel htmlFor="interaction-summary">Resumo</FieldLabel>
                <Textarea
                  {...field}
                  id="interaction-summary"
                  rows={3}
                  placeholder="ex.: Revisão anual da carteira; cliente quer aumentar o aporte mensal."
                  aria-invalid={fieldState.invalid}
                />
                <FieldError errors={[fieldState.error]} />
              </Field>
            )}
          />
          <div className="flex justify-end">
            <Button type="submit" disabled={createMutation.isPending}>
              {createMutation.isPending ? "Registrando..." : "Registrar interação"}
            </Button>
          </div>
        </FieldGroup>
      </form>

      {isPending ? (
        <div className="space-y-3">
          <Skeleton className="h-16 w-full" />
          <Skeleton className="h-16 w-full" />
        </div>
      ) : !entries?.length ? (
        <div className="flex flex-col items-center gap-2 py-6 text-center text-sm text-muted-foreground">
          <HistoryIcon className="size-5" />
          Nenhuma interação registrada ainda.
        </div>
      ) : (
        <ol className="relative ml-4 space-y-4 border-l pl-8">
          {entries.map((entry) => {
            const { icon: Icon, className } = STYLES[entry.source === "WHATSAPP" ? "WHATSAPP" : (entry.type ?? "NOTE")];
            return (
              <li key={`${entry.source}-${entry.id}`} className="relative">
                <span
                  className={cn(
                    "absolute top-0.5 -left-12 flex size-8 items-center justify-center rounded-full",
                    className,
                  )}
                >
                  <Icon className="size-4" />
                </span>
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0">
                    <p className="text-sm font-medium">{entryTitle(entry)}</p>
                    <p className="text-xs text-muted-foreground">
                      {formatDateTime(entry.occurredAt)}
                      {entry.author && ` · ${entry.author.name}`}
                    </p>
                  </div>
                  {canDelete(entry) && (
                    <Button
                      variant="ghost"
                      size="icon-sm"
                      aria-label="Excluir interação"
                      onClick={() => setDeleting(entry)}
                    >
                      <Trash2Icon />
                    </Button>
                  )}
                </div>
                {entryText(entry) && (
                  <p className="mt-1 text-sm whitespace-pre-wrap wrap-break-word">{entryText(entry)}</p>
                )}
              </li>
            );
          })}
        </ol>
      )}

      <ConfirmDialog
        open={deleting !== null}
        onOpenChange={(open) => !open && setDeleting(null)}
        title="Excluir interação?"
        description="O registro será removido do histórico do cliente. Esta ação não pode ser desfeita."
        pending={removeMutation.isPending}
        onConfirm={() => deleting && removeMutation.mutate(deleting)}
      />
    </div>
  );
}
