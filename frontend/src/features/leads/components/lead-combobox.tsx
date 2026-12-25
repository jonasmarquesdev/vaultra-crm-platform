"use client";

import { CheckIcon, ChevronsUpDownIcon } from "lucide-react";
import { useState } from "react";

import { MaskedPhone } from "@/components/phone-number";
import { Button } from "@/components/ui/button";
import {
  Command,
  CommandEmpty,
  CommandGroup,
  CommandInput,
  CommandItem,
  CommandList,
} from "@/components/ui/command";
import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover";
import { useDebouncedValue } from "@/hooks/use-debounced-value";
import { cn } from "@/lib/utils";
import type { LeadRef } from "@/types/api";

import { useLeadSearch } from "../api";

type LeadComboboxProps = {
  id?: string;
  value: LeadRef | null;
  onChange: (lead: LeadRef | null) => void;
  placeholder?: string;
  allowClear?: boolean;
  invalid?: boolean;
  disabled?: boolean;
};

/** Seleção de lead com busca no servidor. */
export function LeadCombobox({
  id,
  value,
  onChange,
  placeholder = "Selecione um lead",
  allowClear = false,
  invalid,
  disabled,
}: LeadComboboxProps) {
  const [open, setOpen] = useState(false);
  const [term, setTerm] = useState("");
  const debouncedTerm = useDebouncedValue(term, 250);
  const { data, isFetching } = useLeadSearch(debouncedTerm, open);
  const leads = data?.content ?? [];

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button
          id={id}
          type="button"
          variant="outline"
          role="combobox"
          aria-expanded={open}
          aria-invalid={invalid}
          disabled={disabled}
          className="w-full justify-between font-normal"
        >
          <span className={cn("truncate", !value && "text-muted-foreground")}>{value?.name ?? placeholder}</span>
          <ChevronsUpDownIcon className="opacity-50" />
        </Button>
      </PopoverTrigger>
      <PopoverContent className="w-(--radix-popover-trigger-width) p-0" align="start">
        <Command shouldFilter={false}>
          <CommandInput placeholder="Buscar por nome, e-mail ou telefone" value={term} onValueChange={setTerm} />
          <CommandList>
            <CommandEmpty>{isFetching ? "Buscando..." : "Nenhum lead encontrado."}</CommandEmpty>
            <CommandGroup>
              {allowClear && value && (
                <CommandItem
                  value="__clear__"
                  onSelect={() => {
                    onChange(null);
                    setOpen(false);
                  }}
                >
                  <span className="text-muted-foreground">Nenhum lead</span>
                </CommandItem>
              )}
              {leads.map((lead) => (
                <CommandItem
                  key={lead.id}
                  value={lead.id}
                  onSelect={() => {
                    onChange({ id: lead.id, name: lead.name });
                    setOpen(false);
                  }}
                >
                  <CheckIcon className={cn(value?.id === lead.id ? "opacity-100" : "opacity-0")} />
                  <span className="grid">
                    <span>{lead.name}</span>
                    <span className="text-xs text-muted-foreground">
                      {lead.phone ? <MaskedPhone value={lead.phone} /> : (lead.email ?? "")}
                    </span>
                  </span>
                </CommandItem>
              ))}
            </CommandGroup>
          </CommandList>
        </Command>
      </PopoverContent>
    </Popover>
  );
}
