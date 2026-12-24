import { useQuery } from "@tanstack/react-query";

import { api, request } from "@/lib/api-client";
import { hardNavigate } from "@/lib/navigation";
import type { MeResponse } from "@/types/api";

import type { CreateTenantValues, LoginValues, RegisterValues } from "./schemas";
import { announceSession } from "./session-sync";

export const meQueryKey = ["me"] as const;

/** Abre uma sessão nova, que vale para o navegador todo, e avisa as outras abas. */
async function startSession(path: string, body: unknown): Promise<MeResponse> {
  const me = await request<MeResponse>(path, { method: "POST", body });
  announceSession(me);
  return me;
}

export function login(values: LoginValues): Promise<MeResponse> {
  return startSession("/api/auth/login", values);
}

export function register(values: RegisterValues): Promise<MeResponse> {
  return startSession("/api/auth/register", values);
}

/**
 * Troca a empresa ativa. Depois dela, recarregue a página ({@code hardNavigate}): nada do que está em memória é da nova
 * empresa, e a conexão de tempo real ainda é da anterior.
 */
export function switchTenant(tenantId: string): Promise<MeResponse> {
  return startSession("/api/auth/switch-tenant", { tenantId });
}

/** Cria outra empresa com a conta atual e entra nela como administrador. Vale o mesmo aviso de {@link switchTenant}. */
export function createTenant(values: CreateTenantValues): Promise<MeResponse> {
  return startSession("/api/auth/create-tenant", values);
}

/**
 * Sai da equipe da empresa ativa. Devolve a sessão na próxima empresa da pessoa ou {@code null} se não houver outra, e
 * aí a sessão acabou. Vale o mesmo aviso de {@link switchTenant}.
 */
export async function leaveTeam(): Promise<MeResponse | null> {
  const me = await request<MeResponse | undefined>("/api/auth/leave-team", { method: "POST", body: {} });
  if (!me) {
    return null;
  }
  announceSession(me);
  return me;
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
