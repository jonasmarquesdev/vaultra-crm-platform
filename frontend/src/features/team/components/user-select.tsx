"use client";

import { FilterTrigger } from "@/components/filter-trigger";
import { PersonAvatar } from "@/components/person-avatar";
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
  /** Mostra o avatar ao lado de cada nome. */
  withAvatar?: boolean;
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
  withAvatar,
  filterLabel,
}: UserSelectProps) {
  const filtering = mode === "filter";
  const options = useTeamOptions(!filtering);
  const members = useMembers(filtering);
  const { isPending } = filtering ? members : options;
  const users = filtering ? members.data?.filter((member) => member.active) : options.data;
  const formerMembers = filtering
    ? members.data?.filter((member) => !member.active)
    : current && !users?.some((user) => user.id === current.id)
      ? [current]
      : [];
  // Sem a lista da equipe, o responsável atual já aparece, mas ainda não dá para saber se ele saiu.
  const formerSuffix = users ? " (fora da equipe)" : "";
  const placeholder = isPending ? "Carregando..." : idlePlaceholder;

  const label = (text: string, user: UserRef | null) =>
    withAvatar ? (
      <>
        <PersonAvatar name={user?.name} seed={user?.id} size="sm" />
        <span>{text}</span>
      </>
    ) : (
      text
    );
  const item = (user: UserRef, suffix = "") => (
    <SelectItem key={user.id} value={user.id} textValue={user.name}>
      {label(user.name + suffix, user)}
    </SelectItem>
  );

  return (
    <Select value={value} onValueChange={onValueChange} disabled={disabled || isPending}>
      {filterLabel ? (
        <FilterTrigger label={filterLabel} placeholder={placeholder} className={className} />
      ) : (
        <SelectTrigger id={id} aria-invalid={invalid} aria-label={ariaLabel} className={className ?? "w-full"}>
          <SelectValue placeholder={label(placeholder, null)} />
        </SelectTrigger>
      )}
      <SelectContent>
        {emptyLabel && <SelectItem value={NO_USER}>{emptyLabel}</SelectItem>}
        {users?.map((user) => item(user))}
        {formerMembers?.map((user) => item(user, formerSuffix))}
      </SelectContent>
    </Select>
  );
}
