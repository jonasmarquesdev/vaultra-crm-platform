import { z } from "zod";

export const catalogItemSchema = z.object({
  name: z.string().trim().min(2, "Informe o nome").max(80, "Use no máximo 80 caracteres"),
});

export type CatalogItemValues = z.infer<typeof catalogItemSchema>;
