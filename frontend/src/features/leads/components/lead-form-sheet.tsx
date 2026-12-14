"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useEffect } from "react";
import { Controller, useForm } from "react-hook-form";
import { toast } from "sonner";

import { Button } from "@/components/ui/button";
import { Field, FieldError, FieldGroup, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetFooter,
  SheetHeader,
  SheetTitle,
} from "@/components/ui/sheet";
import { Textarea } from "@/components/ui/textarea";
import { useSession } from "@/features/auth/session-context";
import { UserSelect } from "@/features/team/components/user-select";
import { errorMessage } from "@/lib/api-client";
import { applyServerErrors } from "@/lib/forms";
import { leadSourceLabels, leadSources, leadStatusLabels, leadStatuses } from "@/lib/labels";
import type { Lead } from "@/types/api";

import { createLead, leadKeys, updateLead } from "../api";
import {
  LEAD_FORM_FIELDS,
  leadFormSchema,
  leadToFormValues,
  toLeadRequest,
  type LeadFormValues,
} from "../schemas";

type LeadFormSheetProps = {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  /** Lead em edição; ausente para cadastro. */
  lead?: Lead | null;
};

/**
 * Opção "vazia" do responsável conforme a regra do backend: sem responsável no cadastro vira o próprio
 * usuário; na edição, enviar vazio mantém o atual (não há como desatribuir).
 */
function ownerEmptyLabel(lead?: Lead | null): string | undefined {
  if (!lead) {
    return "Eu mesmo";
  }
  return lead.owner ? undefined : "Sem responsável";
}

export function LeadFormSheet({ open, onOpenChange, lead }: LeadFormSheetProps) {
  const { isAdmin } = useSession();
  const queryClient = useQueryClient();
  const form = useForm<LeadFormValues>({
    resolver: zodResolver(leadFormSchema),
    defaultValues: leadToFormValues(lead),
  });

  useEffect(() => {
    if (open) {
      form.reset(leadToFormValues(lead));
    }
  }, [open, lead, form]);

  const mutation = useMutation({
    mutationFn: (values: LeadFormValues) =>
      lead ? updateLead(lead.id, toLeadRequest(values)) : createLead(toLeadRequest(values)),
    onSuccess: async () => {
      toast.success(lead ? "Lead atualizado" : "Lead cadastrado");
      await queryClient.invalidateQueries({ queryKey: leadKeys.all });
      onOpenChange(false);
    },
    onError: (error) => {
      if (!applyServerErrors(error, form.setError, LEAD_FORM_FIELDS)) {
        toast.error(errorMessage(error));
      }
    },
  });

  return (
    <Sheet open={open} onOpenChange={onOpenChange}>
      <SheetContent className="w-full overflow-y-auto sm:max-w-lg">
        <SheetHeader>
          <SheetTitle>{lead ? "Editar lead" : "Novo lead"}</SheetTitle>
          <SheetDescription>Dados de contato e qualificação do lead.</SheetDescription>
        </SheetHeader>
        <form
          id="lead-form"
          className="px-4"
          noValidate
          onSubmit={form.handleSubmit((values) => mutation.mutate(values))}
        >
          <FieldGroup>
            <Controller
              control={form.control}
              name="name"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="lead-name">Nome</FieldLabel>
                  <Input {...field} id="lead-name" aria-invalid={fieldState.invalid} />
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
            <div className="grid gap-4 sm:grid-cols-2">
              <Controller
                control={form.control}
                name="phone"
                render={({ field, fieldState }) => (
                  <Field data-invalid={fieldState.invalid}>
                    <FieldLabel htmlFor="lead-phone">Telefone (WhatsApp)</FieldLabel>
                    <Input
                      {...field}
                      id="lead-phone"
                      type="tel"
                      placeholder="+55 11 99999-9999"
                      aria-invalid={fieldState.invalid}
                    />
                    <FieldError errors={[fieldState.error]} />
                  </Field>
                )}
              />
              <Controller
                control={form.control}
                name="email"
                render={({ field, fieldState }) => (
                  <Field data-invalid={fieldState.invalid}>
                    <FieldLabel htmlFor="lead-email">E-mail</FieldLabel>
                    <Input {...field} id="lead-email" type="email" aria-invalid={fieldState.invalid} />
                    <FieldError errors={[fieldState.error]} />
                  </Field>
                )}
              />
            </div>
            <div className="grid gap-4 sm:grid-cols-2">
              <Controller
                control={form.control}
                name="source"
                render={({ field, fieldState }) => (
                  <Field data-invalid={fieldState.invalid}>
                    <FieldLabel htmlFor="lead-source">Origem</FieldLabel>
                    <Select value={field.value} onValueChange={field.onChange}>
                      <SelectTrigger id="lead-source" className="w-full" aria-invalid={fieldState.invalid}>
                        <SelectValue />
                      </SelectTrigger>
                      <SelectContent>
                        {leadSources.map((source) => (
                          <SelectItem key={source} value={source}>
                            {leadSourceLabels[source]}
                          </SelectItem>
                        ))}
                      </SelectContent>
                    </Select>
                    <FieldError errors={[fieldState.error]} />
                  </Field>
                )}
              />
              <Controller
                control={form.control}
                name="status"
                render={({ field, fieldState }) => (
                  <Field data-invalid={fieldState.invalid}>
                    <FieldLabel htmlFor="lead-status">Status</FieldLabel>
                    <Select value={field.value} onValueChange={field.onChange}>
                      <SelectTrigger id="lead-status" className="w-full" aria-invalid={fieldState.invalid}>
                        <SelectValue />
                      </SelectTrigger>
                      <SelectContent>
                        {leadStatuses.map((status) => (
                          <SelectItem key={status} value={status}>
                            {leadStatusLabels[status]}
                          </SelectItem>
                        ))}
                      </SelectContent>
                    </Select>
                    <FieldError errors={[fieldState.error]} />
                  </Field>
                )}
              />
            </div>
            {isAdmin && (
              <Controller
                control={form.control}
                name="ownerId"
                render={({ field, fieldState }) => (
                  <Field data-invalid={fieldState.invalid}>
                    <FieldLabel htmlFor="lead-owner">Responsável</FieldLabel>
                    <UserSelect
                      id="lead-owner"
                      value={field.value}
                      onValueChange={field.onChange}
                      emptyLabel={ownerEmptyLabel(lead)}
                      invalid={fieldState.invalid}
                    />
                    <FieldError errors={[fieldState.error]} />
                  </Field>
                )}
              />
            )}
            <Controller
              control={form.control}
              name="notes"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="lead-notes">Notas</FieldLabel>
                  <Textarea {...field} id="lead-notes" rows={5} aria-invalid={fieldState.invalid} />
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
          </FieldGroup>
        </form>
        <SheetFooter>
          <Button type="submit" form="lead-form" disabled={mutation.isPending}>
            {mutation.isPending ? "Salvando..." : "Salvar"}
          </Button>
          <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
            Cancelar
          </Button>
        </SheetFooter>
      </SheetContent>
    </Sheet>
  );
}
