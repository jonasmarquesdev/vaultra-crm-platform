"use client";

import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useState } from "react";

import { Badge } from "@/components/ui/badge";
import { useRealtimeStatus, type RealtimeStatus } from "@/features/realtime/realtime-provider";
import { useDebouncedValue } from "@/hooks/use-debounced-value";
import { cn } from "@/lib/utils";

import { useConversation, useConversations } from "../api";
import { ConversationList } from "./conversation-list";
import { ConversationPane } from "./conversation-pane";

const STATUS_LABEL: Record<RealtimeStatus, string> = {
  connecting: "Conectando...",
  open: "Tempo real ativo",
  closed: "Desconectado",
};

export function InboxView() {
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const selectedId = searchParams.get("c");
  const [search, setSearch] = useState("");
  const debouncedSearch = useDebouncedValue(search);
  const realtime = useRealtimeStatus();

  const { data: page, isPending } = useConversations(debouncedSearch);
  const fromList = page?.content.find((item) => item.id === selectedId) ?? null;
  // Conversa aberta por link (ex.: "Abrir conversa" no lead) pode não estar na página carregada da lista.
  const { data: fetched } = useConversation(fromList ? null : selectedId);
  const selected = fromList ?? fetched ?? null;

  const select = (id: string) => {
    const params = new URLSearchParams(searchParams.toString());
    params.set("c", id);
    router.replace(`${pathname}?${params.toString()}`, { scroll: false });
  };

  return (
    <div className="flex min-h-0 flex-1 flex-col gap-3">
      <div className="flex items-center justify-between">
        <div>
          <h2 className="text-2xl font-semibold tracking-tight">Atendimento</h2>
          <p className="text-sm text-muted-foreground">Conversas do WhatsApp da empresa, compartilhadas pela equipe.</p>
        </div>
        <Badge variant="outline" className="gap-1.5">
          <span
            className={cn(
              "size-2 rounded-full",
              realtime === "open" ? "bg-success" : realtime === "connecting" ? "bg-warning" : "bg-destructive",
            )}
          />
          {STATUS_LABEL[realtime]}
        </Badge>
      </div>
      <div className="grid h-[calc(100svh-12rem)] min-h-[480px] grid-rows-[40%_1fr] overflow-hidden rounded-xl border bg-card md:grid-cols-[320px_1fr] md:grid-rows-1">
        <ConversationList
          conversations={page?.content}
          loading={isPending}
          selectedId={selectedId}
          onSelect={select}
          search={search}
          onSearchChange={setSearch}
        />
        <ConversationPane conversation={selected} />
      </div>
    </div>
  );
}
