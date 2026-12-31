"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { AlertCircleIcon, CheckCheckIcon, CheckIcon, ClockIcon, MessageSquareIcon } from "lucide-react";
import { Fragment, useEffect, useRef } from "react";
import { toast } from "sonner";

import { EmptyState } from "@/components/empty-state";
import { PersonAvatar } from "@/components/person-avatar";
import { MaskedPhone, PhoneNumber } from "@/components/phone-number";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip";
import { useToday } from "@/hooks/use-today";
import { errorMessage } from "@/lib/api-client";
import { formatDateTime, formatDayLabel, formatTime } from "@/lib/format";
import { messageStatusLabels } from "@/lib/labels";
import { cn } from "@/lib/utils";
import type { ConversationSummary, Message } from "@/types/api";

import {
  HISTORY_PAGE_SIZE,
  clearUnread,
  fetchOlderMessages,
  inboxKeys,
  markConversationAsRead,
  useMessages,
} from "../api";
import { useConversationPresence } from "../use-conversation-presence";
import { ConversationActions } from "./conversation-actions";
import { ConversationAssignee } from "./conversation-assignee";
import { ConversationLead } from "./conversation-lead";
import { ConversationPresence, TypingIndicator } from "./conversation-presence";
import { MessageComposer } from "./message-composer";

function StatusIcon({ message }: { message: Message }) {
  const icon = {
    PENDING: <ClockIcon className="size-3.5" />,
    SENT: <CheckIcon className="size-3.5" />,
    DELIVERED: <CheckCheckIcon className="size-3.5" />,
    READ: <CheckCheckIcon className="size-3.5 text-brand-accent" />,
    FAILED: <AlertCircleIcon className="size-3.5" />,
    RECEIVED: null,
  }[message.status];
  if (!icon) {
    return null;
  }
  return (
    <Tooltip>
      <TooltipTrigger asChild>
        <span className="inline-flex">
          {icon}
          <span className="sr-only">{messageStatusLabels[message.status]}</span>
        </span>
      </TooltipTrigger>
      <TooltipContent>
        {messageStatusLabels[message.status]}
        {message.errorMessage ? `: ${message.errorMessage}` : ""}
      </TooltipContent>
    </Tooltip>
  );
}

/** @param showSender mostra quem enviou; fica de fora quando a mensagem de cima é da mesma pessoa. */
function MessageBubble({ message, showSender }: { message: Message; showSender: boolean }) {
  const outbound = message.direction === "OUTBOUND";
  return (
    <div className={cn("flex flex-col gap-1", outbound ? "items-end" : "items-start")}>
      {showSender && message.sentBy && (
        <span className="pt-1 text-xs font-medium text-muted-foreground">{message.sentBy.name}</span>
      )}
      <div
        className={cn(
          "max-w-[75%] rounded-2xl px-3 py-2 text-sm shadow-xs",
          outbound ? "rounded-br-sm bg-brand text-brand-foreground" : "rounded-bl-sm bg-muted",
          message.status === "FAILED" && "ring-2 ring-destructive/50",
        )}
      >
        <p className="wrap-break-word whitespace-pre-wrap">{message.body}</p>
        <div
          className={cn(
            "mt-1 flex items-center justify-end gap-1 text-[0.7rem]",
            outbound ? "text-brand-foreground/80" : "text-muted-foreground",
          )}
          title={formatDateTime(message.occurredAt)}
        >
          <span>{formatTime(message.occurredAt)}</span>
          {outbound && <StatusIcon message={message} />}
        </div>
      </div>
    </div>
  );
}

function MessageHistory({ messages }: { messages: Message[] }) {
  const today = useToday();
  return messages.map((message, index) => {
    const previous = index > 0 ? messages[index - 1] : null;
    const day = formatDayLabel(message.occurredAt, today);
    const startsDay = !previous || formatDayLabel(previous.occurredAt, today) !== day;
    return (
      <Fragment key={message.id}>
        {startsDay && (
          <div className="flex justify-center py-2">
            <Badge variant="muted">{day}</Badge>
          </div>
        )}
        <MessageBubble message={message} showSender={startsDay || previous.sentBy?.id !== message.sentBy?.id} />
      </Fragment>
    );
  });
}

/** Distância do fim do histórico em que a pessoa ainda está acompanhando a conversa. Inclui o balão "digitando". */
const NEAR_BOTTOM_PX = 160;

export function ConversationPane({ conversation }: { conversation: ConversationSummary | null }) {
  const queryClient = useQueryClient();
  const conversationId = conversation?.id ?? null;
  const { data: messages, isPending } = useMessages(conversationId);
  const bottomRef = useRef<HTMLDivElement>(null);
  const lastMessageId = messages?.at(-1)?.id;
  const { colleagues, onTypingChange } = useConversationPresence(conversationId);
  const typing = colleagues.filter((colleague) => colleague.typing);
  const someoneTyping = typing.length > 0;

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ block: "end" });
  }, [conversationId, lastMessageId]);

  // Mostra quem começou a digitar, a menos que a pessoa esteja lendo mensagens antigas.
  useEffect(() => {
    const history = bottomRef.current?.parentElement;
    if (someoneTyping && history && history.scrollHeight - history.scrollTop - history.clientHeight < NEAR_BOTTOM_PX) {
      bottomRef.current?.scrollIntoView({ block: "end" });
    }
  }, [someoneTyping]);

  const { mutate: markRead } = useMutation({
    mutationFn: (id: string) => markConversationAsRead(id),
    onSuccess: (_, id) => clearUnread(queryClient, id),
  });
  const unread = conversation?.unreadCount ?? 0;

  // Marca como lida ao abrir e sempre que chegar mensagem nova com a conversa aberta.
  useEffect(() => {
    if (conversationId && unread > 0) {
      markRead(conversationId);
    }
  }, [conversationId, unread, markRead]);

  const olderMutation = useMutation({
    mutationFn: ({ id, before }: { id: string; before: string }) => fetchOlderMessages(id, before),
    onSuccess: (older, { id }) => {
      if (older.length === 0) {
        toast.info("Não há mensagens anteriores.");
        return;
      }
      queryClient.setQueryData<Message[]>(inboxKeys.messages(id), (current) => {
        const known = new Set((current ?? []).map((item) => item.id));
        return [...older.filter((item) => !known.has(item.id)), ...(current ?? [])];
      });
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  if (!conversation) {
    return (
      <div className="flex items-center justify-center p-6">
        <EmptyState
          className="border-none"
          icon={MessageSquareIcon}
          title="Selecione uma conversa"
          description="Escolha um contato na lista para ver o histórico e responder."
        />
      </div>
    );
  }

  const oldest = messages?.[0];

  return (
    <div className="@container flex min-h-0 flex-col">
      <div className="flex shrink-0 flex-wrap items-center gap-x-4 gap-y-2 border-b px-4 py-3">
        <div className="flex min-w-0 flex-1 basis-28 items-center gap-3 @md:basis-44">
          <PersonAvatar
            className="size-10 @max-md:hidden"
            name={conversation.contactName}
            seed={conversation.lead?.id ?? conversation.contactPhone}
          />
          <div className="min-w-0">
            <p className="truncate font-medium">
              {conversation.contactName ?? <MaskedPhone value={conversation.contactPhone} />}
            </p>
            <ConversationLead conversation={conversation} />
            <PhoneNumber
              key={conversation.id}
              value={conversation.contactPhone}
              className="text-xs text-muted-foreground"
            />
          </div>
        </div>
        <div className="flex min-w-0 items-center gap-2 @md:gap-3">
          {conversation.status === "CLOSED" && (
            <Badge variant="muted" className="@max-3xl:hidden">
              Encerrada
            </Badge>
          )}
          <ConversationPresence colleagues={colleagues} compact={conversation.status === "CLOSED"} />
          <ConversationAssignee key={conversation.id} conversation={conversation} />
          <ConversationActions key={`${conversation.id}-actions`} conversation={conversation} />
        </div>
      </div>
      <div className="min-h-0 flex-1 space-y-2 overflow-y-auto p-4">
        {isPending ? (
          Array.from({ length: 4 }, (_, index) => (
            <Skeleton key={index} className={cn("h-12 w-2/3", index % 2 === 1 && "ml-auto")} />
          ))
        ) : (
          <>
            {messages && messages.length >= HISTORY_PAGE_SIZE && oldest && (
              <div className="flex justify-center">
                <Button
                  variant="ghost"
                  size="sm"
                  disabled={olderMutation.isPending}
                  onClick={() => olderMutation.mutate({ id: conversation.id, before: oldest.occurredAt })}
                >
                  Carregar mensagens anteriores
                </Button>
              </div>
            )}
            {messages && <MessageHistory messages={messages} />}
            <TypingIndicator colleagues={typing} />
          </>
        )}
        <div ref={bottomRef} />
      </div>
      <MessageComposer conversation={conversation} onTypingChange={onTypingChange} />
    </div>
  );
}
