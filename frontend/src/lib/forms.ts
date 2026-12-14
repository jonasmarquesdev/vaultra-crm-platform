import type { FieldValues, Path, UseFormSetError } from "react-hook-form";

import { ApiError } from "@/lib/api-client";

/**
 * Copia os erros de validação do backend (ProblemDetail.errors) para os campos do formulário.
 * @return {@code true} se algum erro foi associado a um campo.
 */
export function applyServerErrors<T extends FieldValues>(
  error: unknown,
  setError: UseFormSetError<T>,
  fields: readonly Path<T>[],
): boolean {
  if (!(error instanceof ApiError)) {
    return false;
  }
  let applied = false;
  for (const [field, message] of Object.entries(error.fieldErrors)) {
    const match = fields.find((candidate) => candidate === field);
    if (match) {
      setError(match, { type: "server", message });
      applied = true;
    }
  }
  return applied;
}
