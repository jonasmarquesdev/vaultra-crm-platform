import { z } from "zod";

export const memberFormSchema = z.object({
  name: z.string().trim().min(2, "Informe o nome").max(120),
  email: z.email("E-mail inválido").max(254),
  password: z.string().min(8, "Mínimo de 8 caracteres").max(72),
  role: z.enum(["ADMIN_EMPRESA", "VENDEDOR", "ATENDENTE"]),
  jobTitle: z.string().trim().max(60, "Máximo de 60 caracteres"),
});

export type MemberFormValues = z.infer<typeof memberFormSchema>;

export const MEMBER_FORM_FIELDS = ["name", "email", "password", "role", "jobTitle"] as const;

export const jobTitleFormSchema = memberFormSchema.pick({ jobTitle: true });

export type JobTitleFormValues = z.infer<typeof jobTitleFormSchema>;
