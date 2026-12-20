import {
  useInfiniteQuery,
  useMutation,
  useQuery,
  useQueryClient,
  type InfiniteData,
  type QueryClient,
} from "@tanstack/react-query";
import { toast } from "sonner";

import { api, errorMessage } from "@/lib/api-client";
import type { AppNotification, Page, UnreadNotifications } from "@/types/api";

const notificationKeys = {
  all: ["notifications"] as const,
  list: ["notifications", "list"] as const,
  unread: ["notifications", "unread"] as const,
};

const PAGE_SIZE = 20;

export function useUnreadNotifications() {
  return useQuery({
    queryKey: notificationKeys.unread,
    queryFn: ({ signal }) => api<UnreadNotifications>("/notifications/unread-count", { signal }),
    staleTime: Infinity, // mantido atualizado pelo SSE
  });
}

/** Histórico do sino, da mais recente para a mais antiga. Só é usado com a lista aberta. */
export function useNotifications() {
  return useInfiniteQuery({
    queryKey: notificationKeys.list,
    queryFn: ({ pageParam, signal }) =>
      api<Page<AppNotification>>("/notifications", { query: { page: pageParam, size: PAGE_SIZE }, signal }),
    initialPageParam: 0,
    getNextPageParam: (last) => (last.page + 1 < last.totalPages ? last.page + 1 : undefined),
  });
}

export function refreshNotifications(queryClient: QueryClient) {
  return queryClient.invalidateQueries({ queryKey: notificationKeys.all });
}

/** Apaga o destaque na hora; o servidor confirma logo depois e o evento {@code notification.read} recarrega. */
function markAsReadInCache(queryClient: QueryClient, id: string | null) {
  let changed = 0;
  queryClient.setQueryData<InfiniteData<Page<AppNotification>>>(notificationKeys.list, (data) =>
    data
      ? {
          ...data,
          pages: data.pages.map((page) => ({
            ...page,
            content: page.content.map((item) => {
              if (item.read || (id !== null && item.id !== id)) {
                return item;
              }
              changed++;
              return { ...item, read: true };
            }),
          })),
        }
      : data,
  );
  queryClient.setQueryData<UnreadNotifications>(notificationKeys.unread, (current) =>
    current ? { unread: id === null ? 0 : Math.max(0, current.unread - changed) } : current,
  );
}

/** Marca uma notificação como lida ou, com {@code null}, todas. */
export function useMarkAsRead() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: string | null) =>
      api<void>(id === null ? "/notifications/read-all" : `/notifications/${id}/read`, { method: "POST" }),
    onMutate: (id) => markAsReadInCache(queryClient, id),
    onError: (error) => {
      toast.error(errorMessage(error));
      void refreshNotifications(queryClient);
    },
  });
}
