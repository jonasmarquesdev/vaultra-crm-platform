import { z } from "zod";

import { NO_USER } from "@/features/team/constants";
import type { Lead, LeadRequest } from "@/types/api";

const leadStatus = z.enum(["NEW", "CONTACTED", "QUALIFIED", "UNQUALIFIED", "CUSTOMER"]);
const leadSource = z.enum(["WHATSAPP", "WEBSITE", "REFERRAL", "SOCIAL_MEDIA", "EVENT", "OTHER"]);

export const leadFormSchema = z.object({
  name: z.string().trim().min(2, "Informe o nome").max(160),
  phone: z
    .string()
    .trim()
    .refine((value) => {
      const digits = value.replace(/\D/g, "");
      return digits.length === 0 || (digits.length >= 10 && digits.length <= 15);
    }, "Telefone com DDI e DDD, ex.: +55 11 99999-9999"),
  email: z.union([z.literal(""), z.email("E-mail inválido").max(254)]),
  source: leadSource,
  status: leadStatus,
  notes: z.string().max(5000),
  ownerId: z.string(),
});

export type LeadFormValues = z.infer<typeof leadFormSchema>;

export const LEAD_FORM_FIELDS = ["name", "phone", "email", "source", "status", "notes", "ownerId"] as const;

export function leadToFormValues(lead?: Lead | null): LeadFormValues {
  return {
    name: lead?.name ?? "",
    phone: lead?.phone ? `+${lead.phone}` : "",
    email: lead?.email ?? "",
    source: lead?.source ?? "WEBSITE",
    status: lead?.status ?? "NEW",
    notes: lead?.notes ?? "",
    ownerId: lead?.owner?.id ?? NO_USER,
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
    source: values.source,
    status: values.status,
    notes: values.notes.trim() || null,
    ownerId: values.ownerId === NO_USER ? null : values.ownerId,
  };
}
