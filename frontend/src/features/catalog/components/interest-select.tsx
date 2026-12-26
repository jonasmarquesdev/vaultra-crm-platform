"use client";

import { FilterTrigger } from "@/components/filter-trigger";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import type { CatalogRef } from "@/types/api";

import { useCatalog } from "../api";
import { NO_INTEREST } from "../constants";

type InterestSelectProps = {
  id?: string;
  value: string;
  onValueChange: (value: string) => void;
  /** Rótulo da opção vazia (ex.: "Sem interesse", "Todos os interesses"). Omita para não exibir. */
  emptyLabel?: string;
  /**
   * Formulário: só itens ativos, mais o atual se ele tiver sido desativado (para não sumir da tela).
   * Filtro: todos os itens, com os inativos marcados.
   */
  mode?: "form" | "filter";
  current?: CatalogRef | null;
  invalid?: boolean;
  className?: string;
  /** Rótulo acessível quando não há FieldLabel (ex.: filtros). */
  ariaLabel?: string;
  /** Nome do campo à frente do valor ("Interesse: Todos"). Dispensa {@link ariaLabel}. */
  filterLabel?: string;
};

/** Select do catálogo de interesses/serviços da empresa. O valor {@link NO_INTEREST} representa "nenhum". */
export function InterestSelect({
  id,
  value,
  onValueChange,
  emptyLabel,
  mode = "form",
  current,
  invalid,
  className,
  ariaLabel,
  filterLabel,
}: InterestSelectProps) {
  const { data: items = [], isPending } = useCatalog();
  const options =
    mode === "filter"
      ? items
      : items.filter((item) => item.active || item.id === current?.id || item.id === value);
  const placeholder = isPending ? "Carregando..." : "Selecione";
  const missingCurrent = current && !options.some((item) => item.id === current.id);

  return (
    <Select value={value} onValueChange={onValueChange} disabled={isPending}>
      {filterLabel ? (
        <FilterTrigger label={filterLabel} placeholder={placeholder} className={className} />
      ) : (
        <SelectTrigger id={id} aria-invalid={invalid} aria-label={ariaLabel} className={className ?? "w-full"}>
          <SelectValue placeholder={placeholder} />
        </SelectTrigger>
      )}
      <SelectContent>
        {emptyLabel && <SelectItem value={NO_INTEREST}>{emptyLabel}</SelectItem>}
        {options.map((item) => (
          <SelectItem key={item.id} value={item.id}>
            {item.active ? item.name : `${item.name} (desativado)`}
          </SelectItem>
        ))}
        {missingCurrent && (
          <SelectItem value={current.id}>{`${current.name} (desativado)`}</SelectItem>
        )}
      </SelectContent>
    </Select>
  );
}
