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
import { Textarea } from "@/components/ui/textarea";
import { useSession } from "@/features/auth/session-context";
import { LeadCombobox } from "@/features/leads/components/lead-combobox";
import { UserSelect } from "@/features/team/components/user-select";
import { errorMessage } from "@/lib/api-client";
import type { FollowUp } from "@/types/api";

import { createFollowUp, followUpKeys, updateFollowUp } from "../api";
import {
  followUpFormSchema,
  followUpToFormValues,
  toFollowUpRequest,
  type FollowUpFormValues,
} from "../schemas";

type FollowUpFormDialogProps = {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  followUp?: FollowUp | null;
};

export function FollowUpFormDialog({ open, onOpenChange, followUp }: FollowUpFormDialogProps) {
  const { isAdmin } = useSession();
  const queryClient = useQueryClient();
  const form = useForm<FollowUpFormValues>({
    resolver: zodResolver(followUpFormSchema),
    defaultValues: followUpToFormValues(followUp),
  });

  useEffect(() => {
    if (open) {
      form.reset(followUpToFormValues(followUp));
    }
  }, [open, followUp, form]);

  const mutation = useMutation({
    mutationFn: (values: FollowUpFormValues) => {
      const body = toFollowUpRequest(values, followUp);
      return followUp ? updateFollowUp(followUp.id, body) : createFollowUp(body);
    },
    onSuccess: async () => {
      toast.success(followUp ? "Follow-up atualizado" : "Follow-up agendado");
      await queryClient.invalidateQueries({ queryKey: followUpKeys.all });
      onOpenChange(false);
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{followUp ? "Editar follow-up" : "Novo follow-up"}</DialogTitle>
          <DialogDescription>Lembrete com data e hora, vinculado a um lead.</DialogDescription>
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
                      />
                    </Field>
                  )}
                />
              )}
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
