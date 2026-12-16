"use client";

import { PlusIcon, XIcon } from "lucide-react";
import { useState } from "react";

import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { FieldDescription, FieldError, FieldLegend, FieldSet } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";
import type { CatalogPresetId } from "@/types/api";

import { useCatalogPresets } from "../api";

type CatalogPresetPickerProps = {
  preset: CatalogPresetId;
  /** Vazio = usa as sugestões do preset sem alteração. */
  items: string[];
  onPresetChange: (preset: CatalogPresetId) => void;
  onItemsChange: (items: string[]) => void;
  error?: string;
};

/**
 * Onboarding: a empresa escolhe a área de atuação e ajusta as sugestões de interesses/serviços.
 * Se as sugestões não carregarem, a seção some e o backend aplica o catálogo padrão.
 */
export function CatalogPresetPicker({ preset, items, onPresetChange, onItemsChange, error }: CatalogPresetPickerProps) {
  const { data: presets, isPending, isError } = useCatalogPresets();
  const [draft, setDraft] = useState("");

  if (isError) {
    return null;
  }

  const selected = presets?.find((candidate) => candidate.id === preset);
  const shown = items.length > 0 ? items : (selected?.items ?? []);
  const duplicate = shown.some((item) => item.toLowerCase() === draft.trim().toLowerCase());

  function add() {
    const name = draft.trim();
    if (!name || duplicate) {
      return;
    }
    onItemsChange([...shown, name]);
    setDraft("");
  }

  return (
    <FieldSet>
      <FieldLegend>Sua consultoria atua com</FieldLegend>
      {isPending ? (
        <Skeleton className="h-24 w-full rounded-lg" />
      ) : (
        <>
          <div role="radiogroup" aria-label="Área de atuação" className="grid gap-2 sm:grid-cols-2">
            {presets?.map((candidate) => (
              <button
                key={candidate.id}
                type="button"
                role="radio"
                aria-checked={candidate.id === preset}
                onClick={() => onPresetChange(candidate.id)}
                className={cn(
                  "rounded-lg border px-3 py-2 text-left text-sm transition-colors hover:bg-muted",
                  candidate.id === preset && "border-primary bg-primary/5 ring-1 ring-primary",
                )}
              >
                <span className="font-medium">{candidate.label}</span>
                {candidate.isDefault && <span className="text-muted-foreground"> · padrão</span>}
              </button>
            ))}
          </div>
          <FieldDescription>
            Estes serão os interesses e serviços iniciais dos seus leads. Remova ou acrescente agora, ou ajuste
            depois em Configurações › Serviços.
          </FieldDescription>
          <ul className="flex flex-wrap gap-1.5" aria-label="Interesses e serviços iniciais">
            {shown.map((item) => (
              <li key={item}>
                <Badge variant="secondary" className="h-7 gap-1 pr-1 text-sm font-normal">
                  {item}
                  <button
                    type="button"
                    aria-label={`Remover ${item}`}
                    disabled={shown.length === 1}
                    onClick={() => onItemsChange(shown.filter((candidate) => candidate !== item))}
                    className="rounded-sm p-0.5 hover:bg-foreground/10 disabled:opacity-40"
                  >
                    <XIcon className="size-3" />
                  </button>
                </Badge>
              </li>
            ))}
          </ul>
          <div className="flex gap-2">
            <Input
              value={draft}
              maxLength={80}
              placeholder="Adicionar outro serviço"
              aria-label="Adicionar outro serviço"
              onChange={(event) => setDraft(event.target.value)}
              onKeyDown={(event) => {
                if (event.key === "Enter") {
                  event.preventDefault();
                  add();
                }
              }}
            />
            <Button type="button" variant="outline" onClick={add} disabled={!draft.trim() || duplicate}>
              <PlusIcon />
              Adicionar
            </Button>
          </div>
          {duplicate && draft.trim() && <FieldDescription>Esse item já está na lista.</FieldDescription>}
          {error && <FieldError>{error}</FieldError>}
        </>
      )}
    </FieldSet>
  );
}
