import { keepPreviousData, useQuery, type QueryClient } from "@tanstack/react-query";

import { api } from "@/lib/api-client";
import type { ConversationSummary, Message, Page, SendMessageRequest } from "@/types/api";

export const inboxKeys = {
  all: ["conversations"] as const,
  list: (search: string) => ["conversations", "list", search] as const,
  detail: (id: string) => ["conversations", "detail", id] as const,
  messages: (id: string) => ["messages", id] as const,
};

export const HISTORY_PAGE_SIZE = 50;

export function useConversations(search: string) {
  return useQuery({
    queryKey: inboxKeys.list(search),
    queryFn: ({ signal }) =>
      api<Page<ConversationSummary>>("/conversations", { query: { search, size: 50 }, signal }),
    placeholderData: keepPreviousData,
  });
}

export function useConversation(id: string | null) {
  return useQuery({
    queryKey: inboxKeys.detail(id ?? ""),
    queryFn: ({ signal }) => api<ConversationSummary>(`/conversations/${id}`, { signal }),
    enabled: id !== null,
  });
}

export function useMessages(conversationId: string | null) {
  return useQuery({
    queryKey: inboxKeys.messages(conversationId ?? ""),
    queryFn: ({ signal }) =>
      api<Message[]>(`/conversations/${conversationId}/messages`, {
        query: { limit: HISTORY_PAGE_SIZE },
        signal,
      }),
    enabled: conversationId !== null,
    staleTime: Infinity, // mantido atualizado pelo SSE
  });
}

export function fetchOlderMessages(conversationId: string, before: string): Promise<Message[]> {
  return api<Message[]>(`/conversations/${conversationId}/messages`, {
    query: { before, limit: HISTORY_PAGE_SIZE },
  });
}

export function startConversation(leadId: string): Promise<ConversationSummary> {
  return api<ConversationSummary>("/conversations", { method: "POST", body: { leadId } });
}

export function sendMessage(conversationId: string, body: SendMessageRequest): Promise<Message> {
  return api<Message>(`/conversations/${conversationId}/messages`, { method: "POST", body });
}

/** Passa a conversa, e o lead dela, para outra pessoa. Só para o administrador. */
export function assignConversation(conversationId: string, assigneeId: string): Promise<ConversationSummary> {
  return api<ConversationSummary>(`/conversations/${conversationId}/assignee`, { method: "PUT", body: { assigneeId } });
}

export function markConversationAsRead(conversationId: string): Promise<void> {
  return api<void>(`/conversations/${conversationId}/read`, { method: "POST" });
}

// ---- Atualização do cache (compartilhada entre SSE e mutações) ----

/** Recarrega conversas e mensagens; usado quando a conexão de tempo real volta, pois eventos podem ter se perdido. */
export function invalidateInbox(queryClient: QueryClient) {
  return Promise.all([
    queryClient.invalidateQueries({ queryKey: inboxKeys.all }),
    queryClient.invalidateQueries({ queryKey: ["messages"] }),
  ]);
}

/** Insere ou substitui a mensagem mantendo a ordem cronológica. */
export function upsertMessage(queryClient: QueryClient, message: Message): void {
  queryClient.setQueryData<Message[]>(inboxKeys.messages(message.conversationId), (current) => {
    if (!current) {
      return current;
    }
    const index = current.findIndex((item) => item.id === message.id);
    const next = index >= 0 ? current.with(index, message) : [...current, message];
    return next.toSorted((a, b) => a.occurredAt.localeCompare(b.occurredAt));
  });
}

/** Zera o contador de não lidas da conversa onde quer que ela esteja em cache. */
export function clearUnread(queryClient: QueryClient, conversationId: string): void {
  queryClient.setQueryData<ConversationSummary>(inboxKeys.detail(conversationId), (current) =>
    current ? { ...current, unreadCount: 0 } : current,
  );
  queryClient.setQueriesData<Page<ConversationSummary>>({ queryKey: ["conversations", "list"] }, (page) =>
    page
      ? {
          ...page,
          content: page.content.map((item) => (item.id === conversationId ? { ...item, unreadCount: 0 } : item)),
        }
      : page,
  );
}

/** Atualiza a conversa em todas as listas carregadas e reordena pela última mensagem. */
export function upsertConversation(queryClient: QueryClient, conversation: ConversationSummary): void {
  queryClient.setQueryData(inboxKeys.detail(conversation.id), conversation);
  queryClient.setQueriesData<Page<ConversationSummary>>({ queryKey: ["conversations", "list"] }, (page) => {
    if (!page) {
      return page;
    }
    const exists = page.content.some((item) => item.id === conversation.id);
    const content = exists
      ? page.content.map((item) => (item.id === conversation.id ? conversation : item))
      : [conversation, ...page.content];
    return {
      ...page,
      totalElements: exists ? page.totalElements : page.totalElements + 1,
      content: content.toSorted((a, b) => (b.lastMessageAt ?? "").localeCompare(a.lastMessageAt ?? "")),
    };
  });
}
