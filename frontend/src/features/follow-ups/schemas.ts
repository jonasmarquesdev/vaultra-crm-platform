import { z } from "zod";

import { NO_USER } from "@/features/team/constants";
import { isoToLocalDateTime, localDateTimeToIso } from "@/lib/format";
import type { FollowUp, FollowUpKind, FollowUpRequest, LeadRef } from "@/types/api";

export const followUpFormSchema = z.object({
  title: z.string().trim().min(2, "Informe o título").max(160),
  description: z.string().max(5000),
  /** Valor de input datetime-local (horário local do navegador). */
  dueAt: z
    .string()
    .min(1, "Informe data e hora")
    .refine((value) => !Number.isNaN(new Date(value).getTime()), "Data inválida"),
  lead: z.object({ id: z.string(), name: z.string() }).nullable(),
  assigneeId: z.string(),
  kind: z.enum(["FOLLOW_UP", "REVIEW", "RENEWAL", "CHECK_IN"]),
  recurrence: z.enum(["NONE", "MONTHLY", "QUARTERLY", "SEMIANNUAL", "ANNUAL"]),
});

export type FollowUpFormValues = z.infer<typeof followUpFormSchema>;

/** Próxima hora cheia, sugerida como vencimento padrão. */
function nextHour(): string {
  const date = new Date();
  date.setMinutes(0, 0, 0);
  date.setHours(date.getHours() + 1);
  return isoToLocalDateTime(date.toISOString());
}

/** Valores iniciais de um novo follow-up aberto a partir de outra tela (ex.: cliente no pós-venda). */
export type FollowUpDefaults = { lead?: LeadRef | null; kind?: FollowUpKind };

export function followUpToFormValues(followUp?: FollowUp | null, defaults?: FollowUpDefaults): FollowUpFormValues {
  return {
    title: followUp?.title ?? "",
    description: followUp?.description ?? "",
    dueAt: followUp ? isoToLocalDateTime(followUp.dueAt) : nextHour(),
    lead: followUp?.lead ?? defaults?.lead ?? null,
    assigneeId: followUp?.assignee.id ?? NO_USER,
    kind: followUp?.kind ?? defaults?.kind ?? "FOLLOW_UP",
    recurrence: followUp?.recurrence ?? "NONE",
  };
}

export function toFollowUpRequest(values: FollowUpFormValues, followUp?: FollowUp | null): FollowUpRequest {
  return {
    title: values.title,
    description: values.description.trim() || null,
    dueAt: localDateTimeToIso(values.dueAt),
    leadId: values.lead?.id ?? null,
    // Mantém o vínculo com a oportunidade se o lead não mudou.
    dealId: followUp?.deal && followUp.lead?.id === values.lead?.id ? followUp.deal.id : null,
    assigneeId: values.assigneeId === NO_USER ? null : values.assigneeId,
    kind: values.kind,
    recurrence: values.recurrence,
  };
}
