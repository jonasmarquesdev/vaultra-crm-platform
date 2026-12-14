import { z } from "zod";

import { NO_USER } from "@/features/team/constants";
import type { Deal, DealRequest } from "@/types/api";

export const dealFormSchema = z.object({
  title: z.string().trim().min(2, "Informe o título").max(160),
  lead: z
    .object({ id: z.string(), name: z.string() })
    .nullable()
    .refine((lead): boolean => lead !== null, { message: "Selecione o lead" }),
  stageId: z.string().min(1, "Selecione a etapa"),
  /** Valor em reais digitado no formato brasileiro (ex.: 1.500,00). */
  value: z
    .string()
    .trim()
    .refine((value) => value === "" || parseBrl(value) !== null, "Valor inválido"),
  expectedCloseDate: z.string(),
  ownerId: z.string(),
});

export type DealFormValues = z.infer<typeof dealFormSchema>;

/** Converte "1.500,50" ou "1500.50" em número; retorna null se inválido ou negativo. */
export function parseBrl(input: string): number | null {
  const normalized = input.replace(/[R$\s]/g, "");
  const decimal = normalized.includes(",")
    ? normalized.replace(/\./g, "").replace(",", ".")
    : normalized;
  if (!/^\d+(\.\d{1,2})?$/.test(decimal)) {
    return null;
  }
  const value = Number(decimal);
  return Number.isFinite(value) && value >= 0 ? value : null;
}

export function dealToFormValues(deal: Deal | null | undefined, defaultStageId: string): DealFormValues {
  return {
    title: deal?.title ?? "",
    lead: deal?.lead ?? null,
    stageId: deal?.stageId ?? defaultStageId,
    value: deal ? deal.value.toFixed(2).replace(".", ",") : "",
    expectedCloseDate: deal?.expectedCloseDate ?? "",
    ownerId: deal?.owner?.id ?? NO_USER,
  };
}

export function toDealRequest(values: DealFormValues): DealRequest {
  return {
    title: values.title,
    leadId: values.lead?.id ?? "",
    stageId: values.stageId,
    value: values.value === "" ? 0 : (parseBrl(values.value) ?? 0),
    expectedCloseDate: values.expectedCloseDate || null,
    ownerId: values.ownerId === NO_USER ? null : values.ownerId,
  };
}
