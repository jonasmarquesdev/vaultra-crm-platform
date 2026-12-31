import { z } from "zod";

import type { CityState } from "@/types/api";

import { UFS, type Uf } from "./location";

/** O Select não aceita valor vazio. */
export const NO_STATE = "NONE";

type CityStateValues = { city: string; state: Uf | typeof NO_STATE };

/** Campos de cidade e estado de um formulário. Use junto com {@link checkCityState}. */
export const cityStateFields = {
  city: z.string().trim().max(80, "Use no máximo 80 caracteres"),
  state: z.enum([NO_STATE, ...UFS]),
};

/** Cidade e estado são informados juntos ou ficam os dois vazios. */
export function checkCityState({ city, state }: CityStateValues, context: z.RefinementCtx) {
  if (city && state === NO_STATE) {
    context.addIssue({ code: "custom", path: ["state"], message: "Escolha o estado" });
  }
  if (!city && state !== NO_STATE) {
    context.addIssue({ code: "custom", path: ["city"], message: "Informe a cidade" });
  }
}

export function toCityStateValues(value: CityState | null | undefined): CityStateValues {
  return { city: value?.city ?? "", state: value?.state ?? NO_STATE };
}

export function fromCityStateValues({ city, state }: CityStateValues): CityState {
  return { city: city || null, state: state === NO_STATE ? null : state };
}
