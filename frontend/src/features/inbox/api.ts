import { useQuery, useQueryClient, type QueryClient } from "@tanstack/react-query";

import { useSession } from "@/features/auth/session-context";
import { api } from "@/lib/api-client";
import type {
  ConversationCounts,
  ConversationFilter,
  ConversationSummary,
  ConversationViewers,
  Message,
  Page,
  SendMessageRequest,
} from "@/types/api";

/** Fica na chave do cache: é por ela que a conversa atualizada em tempo real entra ou sai de cada lista. */
type ConversationListQuery = { filter: ConversationFilter; userId: string; search: string; size: number };

export const inboxKeys = {
  all: ["conversations"] as const,
  lists: ["conversations", "list"] as const,
  list: (query: ConversationListQuery) => ["conversations", "list", query] as const,
  counts: ["conversations", "counts"] as const,
  detail: (id: string) => ["conversations", "detail", id] as const,
  messages: (id: string) => ["messages", id] as const,
};

export const HISTORY_PAGE_SIZE = 50;

export function useConversations(filter: ConversationFilter, search: string, size: number) {
  const { me } = useSession();
  return useQuery({
    queryKey: inboxKeys.list({ filter, userId: me.id, search, size }),
    queryFn: ({ signal }) => api<Page<ConversationSummary>>("/conversations", { query: { filter, search, size }, signal }),
    // Ao buscar ou carregar mais, a lista anterior fica até a nova chegar; ao trocar de aba, não: seria a de outra aba.
    placeholderData: (previous, previousQuery) =>
      previousQuery?.queryKey[2].filter === filter ? previous : undefined,
  });
}

/** Totais das abas. Ao contrário da lista, não dá para atualizar com o evento: ele não diz de que aba a conversa saiu. */
export function useConversationCounts() {
  return useQuery({
    queryKey: inboxKeys.counts,
    queryFn: ({ signal }) => api<ConversationCounts>("/conversations/counts", { signal }),
  });
}

export function useConversation(id: string | null) {
  const queryClient = useQueryClient();
  return useQuery<ConversationSummary>({
    queryKey: inboxKeys.detail(id ?? ""),
    queryFn: ({ signal }) => api<ConversationSummary>(`/conversations/${id}`, { signal }),
    enabled: id !== null,
    // Se ela já veio em alguma aba, o painel não fica vazio enquanto carrega.
    placeholderData: () =>
      queryClient
        .getQueriesData<Page<ConversationSummary>>({ queryKey: inboxKeys.lists })
        .flatMap(([, page]) => page?.content ?? [])
        .find((item) => item.id === id),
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

/** Tira a conversa das abertas. Recusado se houver mensagem não lida. */
export function closeConversation(conversationId: string): Promise<ConversationSummary> {
  return api<ConversationSummary>(`/conversations/${conversationId}/close`, { method: "PATCH" });
}

export function reopenConversation(conversationId: string): Promise<ConversationSummary> {
  return api<ConversationSummary>(`/conversations/${conversationId}/reopen`, { method: "PATCH" });
}

export function markConversationAsRead(conversationId: string): Promise<void> {
  return api<void>(`/conversations/${conversationId}/read`, { method: "POST" });
}

/** Separa, para a API, as abas e os aparelhos da mesma pessoa. Dura enquanto a página estiver aberta. */
const TAB_ID = Math.random().toString(36).slice(2);

/** Abre a conversa nesta aba ou renova o aviso. Devolve quem está nela. */
export function announcePresence(conversationId: string, typing: boolean): Promise<ConversationViewers> {
  return api<ConversationViewers>(`/conversations/${conversationId}/presence`, {
    method: "PUT",
    body: { tabId: TAB_ID, typing },
  });
}

/** Se a chamada falhar, a API esquece a aba sozinha. */
export function leaveConversation(conversationId: string): void {
  api<void>(`/conversations/${conversationId}/presence/${TAB_ID}`, { method: "DELETE", keepalive: true }).catch(
    () => undefined,
  );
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
  queryClient.setQueriesData<Page<ConversationSummary>>({ queryKey: inboxKeys.lists }, (page) =>
    page
      ? {
          ...page,
          content: page.content.map((item) => (item.id === conversationId ? { ...item, unreadCount: 0 } : item)),
        }
      : page,
  );
}

function belongsTo({ filter, userId }: ConversationListQuery, { status, assignee }: ConversationSummary): boolean {
  return filter === "CLOSED" ? status === "CLOSED" : status === "OPEN" && (filter === "OPEN" || assignee?.id === userId);
}

/** Leva a conversa para as listas carregadas em que ela se encaixa, pela última mensagem, e a tira das outras. */
export function upsertConversation(queryClient: QueryClient, conversation: ConversationSummary): void {
  queryClient.setQueryData(inboxKeys.detail(conversation.id), conversation);
  const lists = queryClient.getQueriesData<Page<ConversationSummary>>({ queryKey: inboxKeys.lists });
  for (const [queryKey, page] of lists) {
    if (!page) {
      continue;
    }
    const query = queryKey[2] as ConversationListQuery;
    const belongs = belongsTo(query, conversation);
    const others = page.content.filter((item) => item.id !== conversation.id);
    const listed = others.length < page.content.length;
    if (belongs && !listed && query.search) {
      // Só a API sabe se a conversa combina com a busca.
      void queryClient.invalidateQueries({ queryKey, exact: true });
    } else if (belongs || listed) {
      const content = belongs
        ? [conversation, ...others].toSorted((a, b) => (b.lastMessageAt ?? "").localeCompare(a.lastMessageAt ?? ""))
        : others;
      queryClient.setQueryData<Page<ConversationSummary>>(queryKey, {
        ...page,
        content,
        totalElements: page.totalElements + content.length - page.content.length,
      });
    }
  }
}
