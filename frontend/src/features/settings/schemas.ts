import { z } from "zod";

import { UFS } from "@/lib/location";
import type { CompanyLocation, WhatsAppChannel, WhatsAppChannelRequest } from "@/types/api";

/** O Select não aceita valor vazio. */
export const NO_STATE = "NONE";

export const companyFormSchema = z
  .object({
    city: z.string().trim().max(80, "Use no máximo 80 caracteres"),
    state: z.enum([NO_STATE, ...UFS]),
  })
  .superRefine(({ city, state }, context) => {
    if (city && state === NO_STATE) {
      context.addIssue({ code: "custom", path: ["state"], message: "Escolha o estado" });
    }
    if (!city && state !== NO_STATE) {
      context.addIssue({ code: "custom", path: ["city"], message: "Informe a cidade" });
    }
  });

export type CompanyFormValues = z.infer<typeof companyFormSchema>;

export const COMPANY_FORM_FIELDS = ["city", "state"] as const;

export function companyToFormValues({ city, state }: CompanyLocation): CompanyFormValues {
  return { city: city ?? "", state: state ?? NO_STATE };
}

export function toCompanyRequest({ city, state }: CompanyFormValues): CompanyLocation {
  return { city: city || null, state: state === NO_STATE ? null : state };
}

export const whatsAppFormSchema = z.object({
  phoneNumberId: z
    .string()
    .trim()
    .min(1, "Informe o Phone Number ID")
    .max(40)
    .regex(/^\d+$/, "O Phone Number ID contém apenas números"),
  displayPhoneNumber: z.string().trim().max(32),
  businessAccountId: z
    .string()
    .trim()
    .max(40)
    .regex(/^\d*$/, "O WABA ID contém apenas números"),
  accessToken: z.string().trim().max(1024),
  active: z.boolean(),
});

export type WhatsAppFormValues = z.infer<typeof whatsAppFormSchema>;

export const WHATSAPP_FORM_FIELDS = [
  "phoneNumberId",
  "displayPhoneNumber",
  "businessAccountId",
  "accessToken",
  "active",
] as const;

export function channelToFormValues(channel: WhatsAppChannel | null | undefined): WhatsAppFormValues {
  return {
    phoneNumberId: channel?.phoneNumberId ?? "",
    displayPhoneNumber: channel?.displayPhoneNumber ?? "",
    businessAccountId: channel?.businessAccountId ?? "",
    accessToken: "",
    active: channel?.active ?? true,
  };
}

export function toChannelRequest(values: WhatsAppFormValues): WhatsAppChannelRequest {
  return {
    phoneNumberId: values.phoneNumberId,
    displayPhoneNumber: values.displayPhoneNumber || null,
    businessAccountId: values.businessAccountId || null,
    // Em branco mantém o token já salvo.
    accessToken: values.accessToken || null,
    active: values.active,
  };
}
