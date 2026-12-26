import { useQuery } from "@tanstack/react-query";

import { api } from "@/lib/api-client";
import type { AddedMember, CreateMemberRequest, Member, UpdateMemberRequest, UserRef } from "@/types/api";

export const teamKeys = {
  all: ["team"] as const,
  options: ["team", "options"] as const,
  members: ["team", "members"] as const,
};

/** Usuários ativos (id e nome) para selects de responsável. Disponível para todos os perfis. */
export function useTeamOptions(enabled = true) {
  return useQuery({
    queryKey: teamKeys.options,
    queryFn: () => api<UserRef[]>("/team/options"),
    staleTime: 5 * 60_000,
    enabled,
  });
}

/** Toda a equipe, com quem saiu. Só para o administrador. */
export function useMembers(enabled = true) {
  return useQuery({
    queryKey: teamKeys.members,
    queryFn: () => api<Member[]>("/team"),
    enabled,
  });
}

export function createMember(body: CreateMemberRequest): Promise<AddedMember> {
  return api<AddedMember>("/team", { method: "POST", body });
}

export function updateMember(id: string, body: UpdateMemberRequest): Promise<Member> {
  return api<Member>(`/team/${id}`, { method: "PATCH", body });
}
