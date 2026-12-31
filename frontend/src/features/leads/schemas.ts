import { z } from "zod";

import { NO_INTEREST } from "@/features/catalog/constants";
import { NO_USER } from "@/features/team/constants";
import { formatMoneyInput, parseMoney } from "@/lib/format";
import { checkCityState, cityStateFields, fromCityStateValues, toCityStateValues } from "@/lib/location-schema";
import type { Lead, LeadRequest } from "@/types/api";

/** Valor dos selects opcionais quando nada foi informado (o Radix Select não aceita string vazia). */
export const NOT_INFORMED = "none";

const leadStatus = z.enum(["NEW", "CONTACTED", "QUALIFIED", "UNQUALIFIED", "CUSTOMER"]);
const leadSource = z.enum(["WHATSAPP", "WEBSITE", "REFERRAL", "SOCIAL_MEDIA", "EVENT", "OTHER"]);
const clientType = z.enum(["PF", "PJ"]);
const timeframe = z.enum(["IMMEDIATE", "UP_TO_3_MONTHS", "UP_TO_12_MONTHS", "NO_RUSH"]);

export const leadFormSchema = z
  .object({
    name: z.string().trim().min(2, "Informe o nome").max(160),
    phone: z
      .string()
      .trim()
      .refine((value) => {
        const digits = value.replace(/\D/g, "");
        return digits.length === 0 || (digits.length >= 10 && digits.length <= 15);
      }, "Telefone com DDI e DDD, ex.: +55 11 99999-9999"),
    email: z.union([z.literal(""), z.email("E-mail inválido").max(254)]),
    occupation: z.string().trim().max(80, "Use no máximo 80 caracteres"),
    ...cityStateFields,
    source: leadSource,
    status: leadStatus,
    notes: z.string().max(5000),
    ownerId: z.string(),
    /** Id do item do catálogo ou {@link NO_INTEREST}. */
    interestId: z.string(),
    // Campos opcionais de qualificação.
    clientType: z.union([z.literal(NOT_INFORMED), clientType]),
    estimatedValue: z
      .string()
      .trim()
      .refine((value) => value === "" || parseMoney(value) !== null, "Valor inválido, ex.: 250.000,00"),
    timeframe: z.union([z.literal(NOT_INFORMED), timeframe]),
  })
  .superRefine(checkCityState);

export type LeadFormValues = z.infer<typeof leadFormSchema>;

export const LEAD_FORM_FIELDS = [
  "name",
  "phone",
  "email",
  "occupation",
  "city",
  "state",
  "source",
  "status",
  "notes",
  "ownerId",
  "interestId",
  "clientType",
  "estimatedValue",
  "timeframe",
] as const;

export function leadToFormValues(lead?: Lead | null): LeadFormValues {
  return {
    name: lead?.name ?? "",
    phone: lead?.phone ? `+${lead.phone}` : "",
    email: lead?.email ?? "",
    occupation: lead?.occupation ?? "",
    ...toCityStateValues(lead),
    source: lead?.source ?? "WEBSITE",
    status: lead?.status ?? "NEW",
    notes: lead?.notes ?? "",
    ownerId: lead?.owner?.id ?? NO_USER,
    interestId: lead?.interest?.id ?? NO_INTEREST,
    clientType: lead?.clientType ?? NOT_INFORMED,
    estimatedValue: formatMoneyInput(lead?.estimatedValue),
    timeframe: lead?.timeframe ?? NOT_INFORMED,
  };
}

/** O backend guarda o telefone só com dígitos (E.164 sem "+"); números sem DDI recebem 55 (Brasil). */
export function toLeadRequest(values: LeadFormValues): LeadRequest {
  const digits = values.phone.replace(/\D/g, "");
  const phone = digits.length === 0 ? null : digits.length <= 11 ? `55${digits}` : digits;
  return {
    name: values.name,
    phone,
    email: values.email || null,
    occupation: values.occupation || null,
    ...fromCityStateValues(values),
    source: values.source,
    status: values.status,
    notes: values.notes.trim() || null,
    ownerId: values.ownerId === NO_USER ? null : values.ownerId,
    interestId: values.interestId === NO_INTEREST ? null : values.interestId,
    clientType: values.clientType === NOT_INFORMED ? null : values.clientType,
    estimatedValue: parseMoney(values.estimatedValue),
    timeframe: values.timeframe === NOT_INFORMED ? null : values.timeframe,
  };
}
