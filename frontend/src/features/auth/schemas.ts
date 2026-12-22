import { z } from "zod";

export const loginSchema = z.object({
  email: z.email("Informe um e-mail válido"),
  password: z.string().min(1, "Informe a senha"),
});

export type LoginValues = z.infer<typeof loginSchema>;

export const registerSchema = z.object({
  companyName: z.string().trim().min(2, "Informe o nome da empresa").max(160),
  name: z.string().trim().min(2, "Informe seu nome").max(120),
  email: z.email("Informe um e-mail válido").max(254),
  password: z
    .string()
    .min(8, "A senha precisa ter pelo menos 8 caracteres")
    .max(72, "A senha pode ter no máximo 72 caracteres"),
  /** Sugestão inicial do catálogo de interesses/serviços. */
  catalogPreset: z.enum(["PLANEJAMENTO", "INVESTIMENTOS", "BPO", "MISTO"]),
  /** Itens já ajustados na tela; vazio = o backend usa os do preset. */
  catalogItems: z
    .array(z.string().trim().min(1).max(80, "Use no máximo 80 caracteres por item"))
    .max(50, "No máximo 50 itens"),
});

export type RegisterValues = z.infer<typeof registerSchema>;

/** Mais uma empresa para quem já tem conta: os mesmos campos do cadastro, menos os da pessoa. */
export const createTenantSchema = registerSchema.pick({ companyName: true, catalogPreset: true, catalogItems: true });

export type CreateTenantValues = z.infer<typeof createTenantSchema>;
