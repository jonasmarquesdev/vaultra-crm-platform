import { z } from "zod";

import { isoToLocalDateTime, localDateTimeToIso } from "@/lib/format";
import type { InteractionRequest } from "@/types/api";

/** Folga para relógios um pouco adiantados (o backend aceita até 5 minutos). */
const CLOCK_SKEW_MS = 5 * 60_000;

export const interactionFormSchema = z.object({
  type: z.enum(["MEETING", "CALL", "WHATSAPP", "EMAIL", "NOTE", "SUPPORT"]),
  summary: z.string().trim().min(1, "Descreva o que aconteceu").max(5000, "Use no máximo 5.000 caracteres"),
  /** Valor de input datetime-local (horário local do navegador). */
  occurredAt: z
    .string()
    .min(1, "Informe quando aconteceu")
    .refine((value) => !Number.isNaN(new Date(value).getTime()), "Data inválida")
    .refine((value) => new Date(value).getTime() <= Date.now() + CLOCK_SKEW_MS, "A data não pode estar no futuro"),
});

export type InteractionFormValues = z.infer<typeof interactionFormSchema>;

export function emptyInteraction(): InteractionFormValues {
  return { type: "MEETING", summary: "", occurredAt: isoToLocalDateTime(new Date().toISOString()) };
}

export function toInteractionRequest(values: InteractionFormValues): InteractionRequest {
  return { type: values.type, summary: values.summary.trim(), occurredAt: localDateTimeToIso(values.occurredAt) };
}
