"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useEffect, useRef } from "react";
import { Controller, useForm } from "react-hook-form";
import { toast } from "sonner";

import { StateSelect } from "@/components/state-select";
import { Button } from "@/components/ui/button";
import { Field, FieldDescription, FieldError, FieldGroup, FieldLabel, FieldSeparator } from "@/components/ui/field";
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
import { InterestSelect } from "@/features/catalog/components/interest-select";
import { UserSelect } from "@/features/team/components/user-select";
import { errorMessage } from "@/lib/api-client";
import { applyServerErrors } from "@/lib/forms";
import {
  clientTypeLabels,
  clientTypes,
  leadSourceLabels,
  leadSources,
  leadStatusLabels,
  leadStatuses,
  leadTimeframeLabels,
  leadTimeframes,
} from "@/lib/labels";
import type { Lead } from "@/types/api";

import { createLead, leadKeys, updateLead } from "../api";
import {
  LEAD_FORM_FIELDS,
  NOT_INFORMED,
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

  const shownId = useRef<string | null>(undefined);
  useEffect(() => {
    if (!open) {
      shownId.current = undefined;
      return;
    }
    const id = lead?.id ?? null;
    // Outra versão do mesmo lead, que alguém salvou agora: atualiza os campos, menos os que a pessoa já mexeu.
    const sameLead = shownId.current === id;
    form.reset(leadToFormValues(lead), { keepDirtyValues: sameLead, keepErrors: sameLead });
    shownId.current = id;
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
      <SheetContent className="overflow-y-auto data-[side=right]:w-full data-[side=right]:sm:max-w-lg">
        <SheetHeader>
          <SheetTitle>{lead ? "Editar lead" : "Novo lead"}</SheetTitle>
          <SheetDescription>Dados de contato, interesse e qualificação do lead.</SheetDescription>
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
            <Controller
              control={form.control}
              name="occupation"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="lead-occupation">Profissão ou ramo</FieldLabel>
                  <Input
                    {...field}
                    id="lead-occupation"
                    placeholder="ex.: Arquiteta ou Clínica médica"
                    aria-invalid={fieldState.invalid}
                  />
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
            <div className="grid gap-4 sm:grid-cols-2">
              <Controller
                control={form.control}
                name="city"
                render={({ field, fieldState }) => (
                  <Field data-invalid={fieldState.invalid}>
                    <FieldLabel htmlFor="lead-city">Cidade</FieldLabel>
                    <Input {...field} id="lead-city" aria-invalid={fieldState.invalid} />
                    <FieldError errors={[fieldState.error]} />
                  </Field>
                )}
              />
              <Controller
                control={form.control}
                name="state"
                render={({ field, fieldState }) => (
                  <Field data-invalid={fieldState.invalid}>
                    <FieldLabel htmlFor="lead-state">Estado</FieldLabel>
                    <StateSelect
                      id="lead-state"
                      value={field.value}
                      onValueChange={field.onChange}
                      invalid={fieldState.invalid}
                    />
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
            <Controller
              control={form.control}
              name="interestId"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="lead-interest">Interesse</FieldLabel>
                  <InterestSelect
                    id="lead-interest"
                    value={field.value}
                    onValueChange={field.onChange}
                    emptyLabel="Não informado"
                    current={lead?.interest}
                    invalid={fieldState.invalid}
                  />
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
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
                      current={lead?.owner}
                      invalid={fieldState.invalid}
                    />
                    <FieldError errors={[fieldState.error]} />
                  </Field>
                )}
              />
            )}
            <FieldSeparator>Qualificação (opcional)</FieldSeparator>
            <div className="grid gap-4 sm:grid-cols-2">
              <Controller
                control={form.control}
                name="clientType"
                render={({ field, fieldState }) => (
                  <Field data-invalid={fieldState.invalid}>
                    <FieldLabel htmlFor="lead-client-type">Tipo de cliente</FieldLabel>
                    <Select value={field.value} onValueChange={field.onChange}>
                      <SelectTrigger id="lead-client-type" className="w-full" aria-invalid={fieldState.invalid}>
                        <SelectValue />
                      </SelectTrigger>
                      <SelectContent>
                        <SelectItem value={NOT_INFORMED}>Não informado</SelectItem>
                        {clientTypes.map((type) => (
                          <SelectItem key={type} value={type}>
                            {clientTypeLabels[type]}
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
                name="timeframe"
                render={({ field, fieldState }) => (
                  <Field data-invalid={fieldState.invalid}>
                    <FieldLabel htmlFor="lead-timeframe">Prazo para decidir</FieldLabel>
                    <Select value={field.value} onValueChange={field.onChange}>
                      <SelectTrigger id="lead-timeframe" className="w-full" aria-invalid={fieldState.invalid}>
                        <SelectValue />
                      </SelectTrigger>
                      <SelectContent>
                        <SelectItem value={NOT_INFORMED}>Não informado</SelectItem>
                        {leadTimeframes.map((timeframe) => (
                          <SelectItem key={timeframe} value={timeframe}>
                            {leadTimeframeLabels[timeframe]}
                          </SelectItem>
                        ))}
                      </SelectContent>
                    </Select>
                    <FieldError errors={[fieldState.error]} />
                  </Field>
                )}
              />
            </div>
            <Controller
              control={form.control}
              name="estimatedValue"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="lead-estimated-value">Patrimônio ou valor estimado (R$)</FieldLabel>
                  <Input
                    {...field}
                    id="lead-estimated-value"
                    inputMode="decimal"
                    placeholder="ex.: 250.000,00"
                    aria-invalid={fieldState.invalid}
                  />
                  {!fieldState.error && (
                    <FieldDescription>Quanto o lead tem ou pretende investir/contratar.</FieldDescription>
                  )}
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
            <Controller
              control={form.control}
              name="notes"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="lead-notes">Observações</FieldLabel>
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
