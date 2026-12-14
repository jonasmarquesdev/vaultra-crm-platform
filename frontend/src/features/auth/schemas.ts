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
});

export type RegisterValues = z.infer<typeof registerSchema>;
