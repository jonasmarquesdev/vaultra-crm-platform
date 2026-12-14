import { useQuery } from "@tanstack/react-query";

import { api, request } from "@/lib/api-client";
import { hardNavigate } from "@/lib/navigation";
import type { MeResponse } from "@/types/api";

import type { LoginValues, RegisterValues } from "./schemas";

export const meQueryKey = ["me"] as const;

export function login(values: LoginValues): Promise<MeResponse> {
  return request<MeResponse>("/api/auth/login", { method: "POST", body: values });
}

export function register(values: RegisterValues): Promise<MeResponse> {
  return request<MeResponse>("/api/auth/register", { method: "POST", body: values });
}

/** Encerra a sessão e recarrega a página para descartar todo o estado do cliente. */
export async function logout(): Promise<void> {
  await request<void>("/api/auth/logout", { method: "POST" }).catch(() => undefined);
  hardNavigate("/login");
}

export function useMe() {
  return useQuery({
    queryKey: meQueryKey,
    queryFn: () => api<MeResponse>("/auth/me"),
    staleTime: 60_000,
  });
}
