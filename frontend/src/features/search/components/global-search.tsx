"use client";

import { KanbanSquareIcon, MessagesSquareIcon, SearchIcon, UserRoundSearchIcon, type LucideIcon } from "lucide-react";
import { useRouter } from "next/navigation";
import { useEffect, useState, type ReactNode } from "react";

import { Button } from "@/components/ui/button";
import { Command, CommandGroup, CommandInput, CommandItem, CommandList } from "@/components/ui/command";
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { useDebouncedValue } from "@/hooks/use-debounced-value";
import { errorMessage } from "@/lib/api-client";
import { formatCurrency, formatPhone } from "@/lib/format";
import { leadStatusLabels } from "@/lib/labels";

import { MIN_SEARCH_LENGTH, useGlobalSearch } from "../api";

const PLACEHOLDER = "Buscar leads, conversas e negócios";

type ResultItemProps = {
  value: string;
  icon: LucideIcon;
  title: string;
  detail: string;
  onSelect: () => void;
};

function ResultItem({ value, icon: Icon, title, detail, onSelect }: ResultItemProps) {
  return (
    <CommandItem value={value} onSelect={onSelect}>
      <Icon className="text-muted-foreground" />
      <span className="grid min-w-0">
        <span className="truncate">{title}</span>
        <span className="truncate text-xs text-muted-foreground">{detail}</span>
      </span>
    </CommandItem>
  );
}

function Hint({ children }: { children: ReactNode }) {
  return (
    <p role="status" className="px-4 py-6 text-center text-sm text-muted-foreground">
      {children}
    </p>
  );
}

function SearchResults({ onNavigate }: { onNavigate: (href: string) => void }) {
  const [term, setTerm] = useState("");
  const typed = term.trim();
  const debounced = useDebouncedValue(typed, 250);
  const { data, error, isFetching, isPlaceholderData } = useGlobalSearch(debounced);

  const tooShort = typed.length < MIN_SEARCH_LENGTH;
  // Enquanto o resultado do termo digitado não chega, o que está na tela é do termo anterior.
  const outdated = typed !== debounced || isPlaceholderData;
  const total = data ? data.leads.length + data.conversations.length + data.deals.length : 0;

  let hint: ReactNode = null;
  if (tooShort) {
    hint = "Digite um nome, telefone, e-mail ou título de oportunidade.";
  } else if (error && !outdated) {
    hint = errorMessage(error);
  } else if (total === 0) {
    hint = outdated || isFetching ? "Buscando..." : `Nenhum resultado para "${typed}".`;
  }

  return (
    <Command shouldFilter={false} label={PLACEHOLDER}>
      <CommandInput placeholder={PLACEHOLDER} value={term} onValueChange={setTerm} />
      <CommandList className="max-h-[60svh]" aria-busy={outdated}>
        {hint ? (
          <Hint>{hint}</Hint>
        ) : (
          data && (
            <>
              {data.leads.length > 0 && (
                <CommandGroup heading="Leads">
                  {data.leads.map((lead) => (
                    <ResultItem
                      key={lead.id}
                      value={`lead-${lead.id}`}
                      icon={UserRoundSearchIcon}
                      title={lead.name}
                      detail={[leadStatusLabels[lead.status], lead.phone ? formatPhone(lead.phone) : lead.email]
                        .filter(Boolean)
                        .join(" · ")}
                      onSelect={() => onNavigate(`/leads?lead=${lead.id}`)}
                    />
                  ))}
                </CommandGroup>
              )}
              {data.conversations.length > 0 && (
                <CommandGroup heading="Conversas">
                  {data.conversations.map((conversation) => (
                    <ResultItem
                      key={conversation.id}
                      value={`conversation-${conversation.id}`}
                      icon={MessagesSquareIcon}
                      title={conversation.contactName ?? formatPhone(conversation.contactPhone)}
                      detail={conversation.lastMessagePreview ?? formatPhone(conversation.contactPhone)}
                      onSelect={() => onNavigate(`/atendimento?c=${conversation.id}`)}
                    />
                  ))}
                </CommandGroup>
              )}
              {data.deals.length > 0 && (
                <CommandGroup heading="Negócios">
                  {data.deals.map((deal) => (
                    <ResultItem
                      key={deal.id}
                      value={`deal-${deal.id}`}
                      icon={KanbanSquareIcon}
                      title={deal.title}
                      detail={`${deal.lead.name} · ${deal.stageName} · ${formatCurrency(deal.value)}`}
                      onSelect={() => onNavigate(`/funil?deal=${deal.id}`)}
                    />
                  ))}
                </CommandGroup>
              )}
            </>
          )
        )}
      </CommandList>
    </Command>
  );
}

/** Busca do topo. Abre pelo campo (ícone, em telas estreitas) ou por Ctrl+K / ⌘K, em qualquer tela. */
export function GlobalSearch() {
  const router = useRouter();
  const [open, setOpen] = useState(false);

  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if ((event.ctrlKey || event.metaKey) && !event.shiftKey && !event.altKey && event.key.toLowerCase() === "k") {
        event.preventDefault();
        setOpen((current) => !current);
      }
    };
    document.addEventListener("keydown", onKeyDown);
    return () => document.removeEventListener("keydown", onKeyDown);
  }, []);

  return (
    <>
      <Button
        variant="outline"
        aria-label={PLACEHOLDER}
        aria-haspopup="dialog"
        aria-keyshortcuts="Control+K Meta+K"
        onClick={() => setOpen(true)}
        className="size-8 px-0 font-normal text-muted-foreground lg:w-80 lg:justify-start lg:px-2.5"
      >
        <SearchIcon />
        <span className="hidden truncate lg:inline">{PLACEHOLDER}</span>
        <kbd className="ml-auto hidden font-sans text-xs lg:inline">Ctrl K</kbd>
      </Button>
      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent showCloseButton={false} className="top-[15svh] translate-y-0 overflow-hidden p-0 sm:max-w-lg">
          <DialogHeader className="sr-only">
            <DialogTitle>Busca</DialogTitle>
            <DialogDescription>{PLACEHOLDER}</DialogDescription>
          </DialogHeader>
          <SearchResults
            onNavigate={(href) => {
              setOpen(false);
              router.push(href);
            }}
          />
        </DialogContent>
      </Dialog>
    </>
  );
}
