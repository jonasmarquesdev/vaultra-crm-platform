"use client";

import { FilterTrigger } from "@/components/filter-trigger";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import type { UserRef } from "@/types/api";

import { useMembers, useTeamOptions } from "../api";
import { NO_USER } from "../constants";

type UserSelectProps = {
  id?: string;
  value: string;
  onValueChange: (value: string) => void;
  /** Rótulo da opção "sem usuário" (ex.: "Sem responsável"). Omita para não exibir a opção. */
  emptyLabel?: string;
  /**
   * Formulário: só quem está na equipe, mais o responsável atual se ele tiver saído (para não sumir da tela).
   * Filtro (só para o administrador): também quem saiu, para achar e repassar os registros que ficaram com a pessoa.
   */
  mode?: "form" | "filter";
  current?: UserRef | null;
  placeholder?: string;
  disabled?: boolean;
  invalid?: boolean;
  className?: string;
  /** Rótulo acessível quando não há FieldLabel (ex.: filtros). */
  ariaLabel?: string;
  /** Nome do campo à frente do valor ("Responsável: Todos"). Dispensa {@link ariaLabel}. */
  filterLabel?: string;
};

/** Select de usuários da empresa. O valor {@link NO_USER} representa "nenhum". */
export function UserSelect({
  id,
  value,
  onValueChange,
  emptyLabel,
  mode = "form",
  current,
  placeholder: idlePlaceholder = "Selecione",
  disabled,
  invalid,
  className,
  ariaLabel,
  filterLabel,
}: UserSelectProps) {
  const filtering = mode === "filter";
  const options = useTeamOptions(!filtering);
  const members = useMembers(filtering);
  const { isPending } = filtering ? members : options;
  const users = filtering ? members.data?.filter((member) => member.active) : options.data;
  const formerMembers = filtering
    ? members.data?.filter((member) => !member.active)
    : users && current && !users.some((user) => user.id === current.id)
      ? [current]
      : [];
  const placeholder = isPending ? "Carregando..." : idlePlaceholder;

  return (
    <Select value={value} onValueChange={onValueChange} disabled={disabled || isPending}>
      {filterLabel ? (
        <FilterTrigger label={filterLabel} placeholder={placeholder} className={className} />
      ) : (
        <SelectTrigger id={id} aria-invalid={invalid} aria-label={ariaLabel} className={className ?? "w-full"}>
          <SelectValue placeholder={placeholder} />
        </SelectTrigger>
      )}
      <SelectContent>
        {emptyLabel && <SelectItem value={NO_USER}>{emptyLabel}</SelectItem>}
        {users?.map((user) => (
          <SelectItem key={user.id} value={user.id}>
            {user.name}
          </SelectItem>
        ))}
        {formerMembers?.map((user) => (
          <SelectItem key={user.id} value={user.id}>{`${user.name} (fora da equipe)`}</SelectItem>
        ))}
      </SelectContent>
    </Select>
  );
}
