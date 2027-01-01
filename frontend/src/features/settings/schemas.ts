import { z } from "zod";

import { checkCityState, cityStateFields } from "@/lib/location-schema";
import type { SiteForm, SiteFormRequest, WhatsAppChannel, WhatsAppChannelRequest } from "@/types/api";

export const companyFormSchema = z.object(cityStateFields).superRefine(checkCityState);

export type CompanyFormValues = z.infer<typeof companyFormSchema>;

export const COMPANY_FORM_FIELDS = ["city", "state"] as const;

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

const MAX_SITE_DOMAINS = 10;

/** Um domínio por linha; vírgulas e espaços também separam. */
function splitDomains(text: string): string[] {
  return text.split(/[\s,;]+/).filter(Boolean);
}

/** O que é um domínio válido fica com o backend, que também tira o "https://" e o caminho. */
export const siteFormSchema = z.object({
  domains: z
    .string()
    .refine((text) => splitDomains(text).length > 0, "Informe o domínio do site")
    .refine((text) => splitDomains(text).length <= MAX_SITE_DOMAINS, `Informe no máximo ${MAX_SITE_DOMAINS} domínios`),
  active: z.boolean(),
});

export type SiteFormValues = z.infer<typeof siteFormSchema>;

export const SITE_FORM_FIELDS = ["domains", "active"] as const;

export function siteFormToValues(siteForm: SiteForm | null): SiteFormValues {
  return { domains: siteForm?.domains.join("\n") ?? "", active: siteForm?.active ?? true };
}

export function toSiteFormRequest(values: SiteFormValues): SiteFormRequest {
  return { domains: splitDomains(values.domains), active: values.active };
}
