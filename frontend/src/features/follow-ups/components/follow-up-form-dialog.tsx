"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useEffect } from "react";
import { Controller, useForm } from "react-hook-form";
import { toast } from "sonner";

import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Field, FieldError, FieldGroup, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Textarea } from "@/components/ui/textarea";
import { useSession } from "@/features/auth/session-context";
import { LeadCombobox } from "@/features/leads/components/lead-combobox";
import { UserSelect } from "@/features/team/components/user-select";
import { errorMessage } from "@/lib/api-client";
import { followUpKindLabels, followUpKinds, recurrenceLabels, recurrences } from "@/lib/labels";
import type { FollowUp } from "@/types/api";

import { createFollowUp, followUpKeys, updateFollowUp } from "../api";
import {
  followUpFormSchema,
  followUpToFormValues,
  toFollowUpRequest,
  type FollowUpDefaults,
  type FollowUpFormValues,
} from "../schemas";

type FollowUpFormDialogProps = {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  followUp?: FollowUp | null;
  /** Pré-preenchimento de uma nova tarefa (lead e tipo). Precisa ser estável, ex.: guardado em estado. */
  defaults?: FollowUpDefaults;
  onSaved?: (followUp: FollowUp) => void;
};

export function FollowUpFormDialog({ open, onOpenChange, followUp, defaults, onSaved }: FollowUpFormDialogProps) {
  const { isAdmin } = useSession();
  const queryClient = useQueryClient();
  const form = useForm<FollowUpFormValues>({
    resolver: zodResolver(followUpFormSchema),
    defaultValues: followUpToFormValues(followUp, defaults),
  });

  useEffect(() => {
    if (open) {
      form.reset(followUpToFormValues(followUp, defaults));
    }
  }, [open, followUp, defaults, form]);

  const mutation = useMutation({
    mutationFn: (values: FollowUpFormValues) => {
      const body = toFollowUpRequest(values, followUp);
      return followUp ? updateFollowUp(followUp.id, body) : createFollowUp(body);
    },
    onSuccess: async (saved) => {
      const repeats = saved.recurrence !== "NONE" ? ` (${recurrenceLabels[saved.recurrence].toLowerCase()})` : "";
      toast.success(followUp ? "Tarefa atualizada" : `Tarefa agendada${repeats}`);
      await queryClient.invalidateQueries({ queryKey: followUpKeys.all });
      onSaved?.(saved);
      onOpenChange(false);
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{followUp ? "Editar tarefa" : "Nova tarefa"}</DialogTitle>
          <DialogDescription>
            Lembrete com data e hora, vinculado a um lead. Tarefas recorrentes geram a próxima ao serem concluídas.
          </DialogDescription>
        </DialogHeader>
        <form
          id="follow-up-form"
          noValidate
          onSubmit={form.handleSubmit((values) => mutation.mutate(values))}
        >
          <FieldGroup>
            <Controller
              control={form.control}
              name="title"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="follow-up-title">Título</FieldLabel>
                  <Input
                    {...field}
                    id="follow-up-title"
                    placeholder="ex.: Enviar proposta revisada"
                    aria-invalid={fieldState.invalid}
                  />
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
            <div className="grid gap-4 sm:grid-cols-2">
              <Controller
                control={form.control}
                name="dueAt"
                render={({ field, fieldState }) => (
                  <Field data-invalid={fieldState.invalid}>
                    <FieldLabel htmlFor="follow-up-due">Data e hora</FieldLabel>
                    <Input {...field} id="follow-up-due" type="datetime-local" aria-invalid={fieldState.invalid} />
                    <FieldError errors={[fieldState.error]} />
                  </Field>
                )}
              />
              {isAdmin && (
                <Controller
                  control={form.control}
                  name="assigneeId"
                  render={({ field }) => (
                    <Field>
                      <FieldLabel htmlFor="follow-up-assignee">Responsável</FieldLabel>
                      <UserSelect
                        id="follow-up-assignee"
                        value={field.value}
                        onValueChange={field.onChange}
                        emptyLabel="Eu mesmo"
                        current={followUp?.assignee}
                      />
                    </Field>
                  )}
                />
              )}
            </div>
            <div className="grid gap-4 sm:grid-cols-2">
              <Controller
                control={form.control}
                name="kind"
                render={({ field }) => (
                  <Field>
                    <FieldLabel htmlFor="follow-up-kind">Tipo</FieldLabel>
                    <Select value={field.value} onValueChange={field.onChange}>
                      <SelectTrigger id="follow-up-kind" className="w-full">
                        <SelectValue />
                      </SelectTrigger>
                      <SelectContent>
                        {followUpKinds.map((kind) => (
                          <SelectItem key={kind} value={kind}>
                            {followUpKindLabels[kind]}
                          </SelectItem>
                        ))}
                      </SelectContent>
                    </Select>
                  </Field>
                )}
              />
              <Controller
                control={form.control}
                name="recurrence"
                render={({ field }) => (
                  <Field>
                    <FieldLabel htmlFor="follow-up-recurrence">Repetição</FieldLabel>
                    <Select value={field.value} onValueChange={field.onChange}>
                      <SelectTrigger id="follow-up-recurrence" className="w-full">
                        <SelectValue />
                      </SelectTrigger>
                      <SelectContent>
                        {recurrences.map((recurrence) => (
                          <SelectItem key={recurrence} value={recurrence}>
                            {recurrenceLabels[recurrence]}
                          </SelectItem>
                        ))}
                      </SelectContent>
                    </Select>
                  </Field>
                )}
              />
            </div>
            <Controller
              control={form.control}
              name="lead"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="follow-up-lead">Lead (opcional)</FieldLabel>
                  <LeadCombobox
                    id="follow-up-lead"
                    value={field.value}
                    onChange={field.onChange}
                    allowClear
                    placeholder="Sem lead vinculado"
                  />
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
            <Controller
              control={form.control}
              name="description"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="follow-up-description">Descrição</FieldLabel>
                  <Textarea {...field} id="follow-up-description" rows={4} aria-invalid={fieldState.invalid} />
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
          </FieldGroup>
        </form>
        <DialogFooter>
          <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
            Cancelar
          </Button>
          <Button type="submit" form="follow-up-form" disabled={mutation.isPending}>
            {mutation.isPending ? "Salvando..." : "Salvar"}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
