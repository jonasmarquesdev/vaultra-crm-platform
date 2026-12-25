"use client";

import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import type { UserRef } from "@/types/api";

import { useTeamOptions } from "../api";
import { NO_USER } from "../constants";

type UserSelectProps = {
  id?: string;
  value: string;
  onValueChange: (value: string) => void;
  /** Rótulo da opção "sem usuário" (ex.: "Sem responsável"). Omita para não exibir a opção. */
  emptyLabel?: string;
  /** Responsável atual do registro: se saiu da equipe, continua na lista, para não sumir da tela. */
  current?: UserRef | null;
  placeholder?: string;
  disabled?: boolean;
  invalid?: boolean;
  className?: string;
};

/** Select de usuários da empresa. O valor {@link NO_USER} representa "nenhum". */
export function UserSelect({
  id,
  value,
  onValueChange,
  emptyLabel,
  current,
  placeholder = "Selecione",
  disabled,
  invalid,
  className,
}: UserSelectProps) {
  const { data: users, isPending } = useTeamOptions();
  const formerMember = users && current && !users.some((user) => user.id === current.id) ? current : null;

  return (
    <Select value={value} onValueChange={onValueChange} disabled={disabled || isPending}>
      <SelectTrigger id={id} aria-invalid={invalid} className={className ?? "w-full"}>
        <SelectValue placeholder={isPending ? "Carregando..." : placeholder} />
      </SelectTrigger>
      <SelectContent>
        {emptyLabel && <SelectItem value={NO_USER}>{emptyLabel}</SelectItem>}
        {users?.map((user) => (
          <SelectItem key={user.id} value={user.id}>
            {user.name}
          </SelectItem>
        ))}
        {formerMember && <SelectItem value={formerMember.id}>{`${formerMember.name} (fora da equipe)`}</SelectItem>}
      </SelectContent>
    </Select>
  );
}
