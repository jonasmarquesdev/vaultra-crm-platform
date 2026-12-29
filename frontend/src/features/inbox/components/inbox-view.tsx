"use client";

import { useQueryClient } from "@tanstack/react-query";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useState } from "react";

import { Badge } from "@/components/ui/badge";
import { useRealtimeRefresh, useRealtimeStatus, type RealtimeStatus } from "@/features/realtime/realtime-provider";
import { useDebouncedValue } from "@/hooks/use-debounced-value";

import { inboxKeys, useConversation, useConversations } from "../api";
import { CONVERSATION_TABS, DEFAULT_TAB } from "../tabs";
import { ConversationList } from "./conversation-list";
import { ConversationPane } from "./conversation-pane";

const REALTIME: Record<RealtimeStatus, { label: string; variant: "success" | "warning" | "destructive" }> = {
  connecting: { label: "Conectando...", variant: "warning" },
  open: { label: "Tempo real", variant: "success" },
  closed: { label: "Desconectado", variant: "destructive" },
};

const PAGE_SIZE = 50;
const COUNT_EVENTS = ["conversation.updated"] as const;

export function InboxView() {
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const queryClient = useQueryClient();
  const selectedId = searchParams.get("c");
  const filter = CONVERSATION_TABS.find((tab) => tab.value === searchParams.get("filter"))?.value ?? DEFAULT_TAB;
  const [search, setSearch] = useState("");
  const [size, setSize] = useState(PAGE_SIZE);
  const debouncedSearch = useDebouncedValue(search);
  const realtime = REALTIME[useRealtimeStatus()];

  useRealtimeRefresh(COUNT_EVENTS, () => void queryClient.invalidateQueries({ queryKey: inboxKeys.counts }));

  const { data: page, isPending, isPlaceholderData } = useConversations(filter, debouncedSearch, size);
  const fromList = page?.content.find((item) => item.id === selectedId) ?? null;
  // A conversa do painel pode não estar na lista: aberta por link, acabou de ser encerrada ou é de outra aba.
  const { data: fetched } = useConversation(fromList ? null : selectedId);
  const selected = fromList ?? fetched ?? null;

  const replaceParams = (change: (params: URLSearchParams) => void) => {
    const params = new URLSearchParams(searchParams.toString());
    change(params);
    router.replace(`${pathname}?${params.toString()}`, { scroll: false });
  };

  return (
    <div className="flex min-h-0 flex-1 flex-col gap-3">
      <div className="flex items-center justify-between gap-3">
        <div>
          <h2 className="text-2xl font-semibold tracking-tight">Atendimento</h2>
          <p className="text-sm text-muted-foreground">WhatsApp da empresa · caixa de entrada compartilhada</p>
        </div>
        <Badge variant={realtime.variant} className="gap-1.5">
          <span className="size-2 rounded-full bg-current" />
          {realtime.label}
        </Badge>
      </div>
      <div className="grid h-[calc(100svh-12rem)] min-h-[480px] grid-rows-[40%_1fr] overflow-hidden rounded-xl border bg-card md:grid-cols-[320px_1fr] md:grid-rows-1">
        <ConversationList
          conversations={page?.content}
          loading={isPending}
          selectedId={selectedId}
          onSelect={(id) => replaceParams((params) => params.set("c", id))}
          filter={filter}
          onFilterChange={(value) => {
            setSize(PAGE_SIZE);
            replaceParams((params) =>
              value === DEFAULT_TAB ? params.delete("filter") : params.set("filter", value),
            );
          }}
          search={search}
          onSearchChange={(value) => {
            setSize(PAGE_SIZE);
            setSearch(value);
          }}
          onLoadMore={
            page && page.content.length < page.totalElements ? () => setSize((current) => current + PAGE_SIZE) : null
          }
          loadingMore={isPlaceholderData}
        />
        <ConversationPane conversation={selected} />
      </div>
    </div>
  );
}
