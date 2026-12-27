"use client";

import { MessagesSquareIcon, SearchIcon } from "lucide-react";

import { EmptyState } from "@/components/empty-state";
import { PersonAvatar } from "@/components/person-avatar";
import { MaskedPhone } from "@/components/phone-number";
import { Badge } from "@/components/ui/badge";
import { InputGroup, InputGroupAddon, InputGroupInput } from "@/components/ui/input-group";
import { ScrollArea } from "@/components/ui/scroll-area";
import { Skeleton } from "@/components/ui/skeleton";
import { useToday } from "@/hooks/use-today";
import { formatDateTime, formatLastMessageTime } from "@/lib/format";
import { cn } from "@/lib/utils";
import type { ConversationSummary } from "@/types/api";

type ConversationListProps = {
  conversations: ConversationSummary[] | undefined;
  loading: boolean;
  selectedId: string | null;
  onSelect: (id: string) => void;
  search: string;
  onSearchChange: (value: string) => void;
};

export function ConversationList({
  conversations,
  loading,
  selectedId,
  onSelect,
  search,
  onSearchChange,
}: ConversationListProps) {
  const today = useToday();
  return (
    <div className="flex min-h-0 flex-col border-b md:border-r md:border-b-0">
      <div className="border-b p-3">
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
      </div>
      <ScrollArea className="min-h-0 flex-1">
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
            title="Nenhuma conversa"
            description="As mensagens recebidas no WhatsApp da empresa aparecem aqui."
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
      </ScrollArea>
    </div>
  );
}
