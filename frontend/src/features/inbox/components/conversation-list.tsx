"use client";

import { MessagesSquareIcon, SearchIcon } from "lucide-react";

import { EmptyState } from "@/components/empty-state";
import { PersonAvatar } from "@/components/person-avatar";
import { MaskedPhone } from "@/components/phone-number";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { InputGroup, InputGroupAddon, InputGroupInput } from "@/components/ui/input-group";
import { ScrollArea } from "@/components/ui/scroll-area";
import { Skeleton } from "@/components/ui/skeleton";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { useToday } from "@/hooks/use-today";
import { formatDateTime, formatLastMessageTime, formatNumber } from "@/lib/format";
import { cn } from "@/lib/utils";
import type { ConversationFilter, ConversationSummary } from "@/types/api";

import { useConversationCounts } from "../api";
import { CONVERSATION_TABS } from "../tabs";

type ConversationListProps = {
  conversations: ConversationSummary[] | undefined;
  loading: boolean;
  selectedId: string | null;
  onSelect: (id: string) => void;
  filter: ConversationFilter;
  onFilterChange: (filter: ConversationFilter) => void;
  search: string;
  onSearchChange: (value: string) => void;
  /** Nulo quando a lista já está completa. */
  onLoadMore: (() => void) | null;
  loadingMore: boolean;
};

export function ConversationList({
  conversations,
  loading,
  selectedId,
  onSelect,
  filter,
  onFilterChange,
  search,
  onSearchChange,
  onLoadMore,
  loadingMore,
}: ConversationListProps) {
  const today = useToday();
  const { data: counts } = useConversationCounts();
  const tabCounts: Partial<Record<ConversationFilter, number>> = { OPEN: counts?.open, MINE: counts?.mine };
  const tab = CONVERSATION_TABS.find((item) => item.value === filter);
  const empty = search.trim()
    ? {
        title: "Nada encontrado nesta aba",
        description: "Procure nas outras abas ou use a busca do topo, que olha todas as conversas.",
      }
    : tab?.empty;

  return (
    <Tabs
      value={filter}
      onValueChange={(value) => onFilterChange(value as ConversationFilter)}
      className="min-h-0 gap-0 border-b md:border-r md:border-b-0"
    >
      <div className="border-b px-3 pt-3">
        <InputGroup>
          <InputGroupAddon>
            <SearchIcon />
          </InputGroupAddon>
          <InputGroupInput
            placeholder="Buscar conversa"
            value={search}
            onChange={(event) => onSearchChange(event.target.value)}
          />
        </InputGroup>
        <TabsList variant="line" className="mt-1 h-10! w-full gap-0 p-0">
          {CONVERSATION_TABS.map(({ value, label }) => (
            <TabsTrigger key={value} value={value} className="after:-bottom-px! data-active:after:bg-primary">
              {label}
              {tabCounts[value] !== undefined && (
                <Badge variant="muted" className="px-1.5 tabular-nums">
                  {formatNumber(tabCounts[value])}
                </Badge>
              )}
            </TabsTrigger>
          ))}
        </TabsList>
      </div>
      <TabsContent key={filter} value={filter} className="min-h-0">
        <ScrollArea className="h-full">
          {loading && !conversations ? (
            <div className="space-y-2 p-3">
              {Array.from({ length: 6 }, (_, index) => (
                <Skeleton key={index} className="h-14 w-full" />
              ))}
            </div>
          ) : !conversations || conversations.length === 0 ? (
            <EmptyState
              className="m-3 border-none"
              icon={MessagesSquareIcon}
              title={empty?.title ?? ""}
              description={empty?.description}
            />
          ) : (
            <ul className="divide-y">
              {conversations.map((conversation) => {
                const name = conversation.contactName ?? <MaskedPhone value={conversation.contactPhone} />;
                return (
                  <li key={conversation.id}>
                    <button
                      type="button"
                      onClick={() => onSelect(conversation.id)}
                      className={cn(
                        "flex w-full items-start gap-3 px-3 py-3 text-left transition-colors hover:bg-muted/60",
                        selectedId === conversation.id && "bg-muted",
                      )}
                    >
                      <PersonAvatar
                        className="size-9"
                        name={conversation.contactName}
                        seed={conversation.lead?.id ?? conversation.contactPhone}
                      />
                      <span className="grid min-w-0 flex-1 grid-cols-1 gap-0.5">
                        <span className="flex items-center justify-between gap-2">
                          <span className="truncate text-sm font-medium">{name}</span>
                          <span
                            className="shrink-0 text-xs text-muted-foreground tabular-nums"
                            title={formatDateTime(conversation.lastMessageAt)}
                          >
                            {formatLastMessageTime(conversation.lastMessageAt, today)}
                          </span>
                        </span>
                        <span className="flex items-center justify-between gap-2">
                          <span className="truncate text-xs text-muted-foreground">
                            {conversation.lastMessagePreview ?? "Sem mensagens"}
                          </span>
                          {conversation.unreadCount > 0 && (
                            <Badge className="h-5 min-w-5 shrink-0 rounded-full px-1.5 tabular-nums">
                              {conversation.unreadCount}
                            </Badge>
                          )}
                        </span>
                      </span>
                    </button>
                  </li>
                );
              })}
            </ul>
          )}
          {conversations && onLoadMore && (
            <div className="border-t p-2">
              <Button variant="ghost" size="sm" className="w-full" disabled={loadingMore} onClick={onLoadMore}>
                {loadingMore ? "Carregando..." : "Carregar mais conversas"}
              </Button>
            </div>
          )}
        </ScrollArea>
      </TabsContent>
    </Tabs>
  );
}
