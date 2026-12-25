"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { Trash2Icon } from "lucide-react";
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
import { useSession } from "@/features/auth/session-context";
import { LeadCombobox } from "@/features/leads/components/lead-combobox";
import { UserSelect } from "@/features/team/components/user-select";
import { errorMessage } from "@/lib/api-client";
import type { Deal, Stage } from "@/types/api";

import { createDeal, pipelineKeys, updateDeal } from "../api";
import { dealFormSchema, dealToFormValues, toDealRequest, type DealFormValues } from "../schemas";
import { showDealWon } from "./deal-won-toast";

type DealFormDialogProps = {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  stages: Stage[];
  deal?: Deal | null;
  /** Etapa sugerida ao criar a partir de uma coluna do quadro. */
  defaultStageId?: string;
  onDelete?: (deal: Deal) => void;
};

export function DealFormDialog({
  open,
  onOpenChange,
  stages,
  deal,
  defaultStageId,
  onDelete,
}: DealFormDialogProps) {
  const { isAdmin } = useSession();
  const queryClient = useQueryClient();
  const initialStage = defaultStageId ?? stages[0]?.id ?? "";
  const form = useForm<DealFormValues>({
    resolver: zodResolver(dealFormSchema),
    defaultValues: dealToFormValues(deal, initialStage),
  });

  useEffect(() => {
    if (open) {
      form.reset(dealToFormValues(deal, initialStage));
    }
  }, [open, deal, initialStage, form]);

  const isWon = (stageId: string | undefined) => stages.find((stage) => stage.id === stageId)?.type === "WON";

  const mutation = useMutation({
    mutationFn: (values: DealFormValues) =>
      deal ? updateDeal(deal.id, toDealRequest(values)) : createDeal(toDealRequest(values)),
    onSuccess: async (saved) => {
      if (isWon(saved.stageId) && !isWon(deal?.stageId)) {
        showDealWon(saved);
      } else {
        toast.success(deal ? "Oportunidade atualizada" : "Oportunidade criada");
      }
      await queryClient.invalidateQueries({ queryKey: pipelineKeys.allDeals });
      onOpenChange(false);
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{deal ? "Editar oportunidade" : "Nova oportunidade"}</DialogTitle>
          <DialogDescription>Valor estimado e etapa do funil.</DialogDescription>
        </DialogHeader>
        <form id="deal-form" noValidate onSubmit={form.handleSubmit((values) => mutation.mutate(values))}>
          <FieldGroup>
            <Controller
              control={form.control}
              name="title"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="deal-title">Título</FieldLabel>
                  <Input
                    {...field}
                    id="deal-title"
                    placeholder="ex.: Planejamento financeiro familiar"
                    aria-invalid={fieldState.invalid}
                  />
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
            <Controller
              control={form.control}
              name="lead"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="deal-lead">Lead</FieldLabel>
                  <LeadCombobox
                    id="deal-lead"
                    value={field.value}
                    onChange={field.onChange}
                    invalid={fieldState.invalid}
                  />
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
            <div className="grid gap-4 sm:grid-cols-2">
              <Controller
                control={form.control}
                name="value"
                render={({ field, fieldState }) => (
                  <Field data-invalid={fieldState.invalid}>
                    <FieldLabel htmlFor="deal-value">Valor estimado (R$)</FieldLabel>
                    <Input
                      {...field}
                      id="deal-value"
                      inputMode="decimal"
                      placeholder="0,00"
                      aria-invalid={fieldState.invalid}
                    />
                    <FieldError errors={[fieldState.error]} />
                  </Field>
                )}
              />
              <Controller
                control={form.control}
                name="expectedCloseDate"
                render={({ field, fieldState }) => (
                  <Field data-invalid={fieldState.invalid}>
                    <FieldLabel htmlFor="deal-close">Previsão de fechamento</FieldLabel>
                    <Input {...field} id="deal-close" type="date" aria-invalid={fieldState.invalid} />
                    <FieldError errors={[fieldState.error]} />
                  </Field>
                )}
              />
            </div>
            <div className="grid gap-4 sm:grid-cols-2">
              <Controller
                control={form.control}
                name="stageId"
                render={({ field, fieldState }) => (
                  <Field data-invalid={fieldState.invalid}>
                    <FieldLabel htmlFor="deal-stage">Etapa</FieldLabel>
                    <Select value={field.value} onValueChange={field.onChange}>
                      <SelectTrigger id="deal-stage" className="w-full" aria-invalid={fieldState.invalid}>
                        <SelectValue />
                      </SelectTrigger>
                      <SelectContent>
                        {stages.map((stage) => (
                          <SelectItem key={stage.id} value={stage.id}>
                            {stage.name}
                          </SelectItem>
                        ))}
                      </SelectContent>
                    </Select>
                    <FieldError errors={[fieldState.error]} />
                  </Field>
                )}
              />
              {isAdmin && (
                <Controller
                  control={form.control}
                  name="ownerId"
                  render={({ field }) => (
                    <Field>
                      <FieldLabel htmlFor="deal-owner">Responsável</FieldLabel>
                      <UserSelect
                        id="deal-owner"
                        value={field.value}
                        onValueChange={field.onChange}
                        emptyLabel={deal ? undefined : "Eu mesmo"}
                        current={deal?.owner}
                      />
                    </Field>
                  )}
                />
              )}
            </div>
          </FieldGroup>
        </form>
        <DialogFooter>
          {deal && onDelete && (
            <Button type="button" variant="destructive" className="sm:mr-auto" onClick={() => onDelete(deal)}>
              <Trash2Icon />
              Excluir
            </Button>
          )}
          <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
            Cancelar
          </Button>
          <Button type="submit" form="deal-form" disabled={mutation.isPending}>
            {mutation.isPending ? "Salvando..." : "Salvar"}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
