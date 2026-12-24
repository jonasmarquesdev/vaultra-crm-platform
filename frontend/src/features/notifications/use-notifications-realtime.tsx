"use client";

import { useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { useEffect, useRef } from "react";
import { toast } from "sonner";

import { billingKeys } from "@/features/billing/api";
import { useRealtimeEvent } from "@/features/realtime/realtime-provider";
import { teamKeys } from "@/features/team/api";

import { refreshNotifications, useMarkAsRead } from "./api";
import { presentNotification } from "./presentation";

const CREATED = ["notification.created"] as const;
const READ = ["notification.read"] as const;

/**
 * Atualiza o sino e mostra o aviso rápido quando chega uma notificação. Com a lista aberta o aviso não aparece,
 * porque a notificação já entra nela, e os que estavam na tela somem para não a cobrir.
 */
export function useNotificationsRealtime(listOpen: boolean) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const { mutate: markAsRead } = useMarkAsRead();
  const shown = useRef<string[]>([]);
  const refresh = () => void refreshNotifications(queryClient);

  useEffect(() => {
    if (listOpen) {
      shown.current.forEach((id) => toast.dismiss(id));
      shown.current = [];
    }
  }, [listOpen]);

  useRealtimeEvent(
    CREATED,
    (notification) => {
      refresh();
      if (notification.type === "MEMBER_LEFT") {
        // A lista da equipe, os selects de responsável e os assentos em uso ainda contam com quem saiu.
        void queryClient.invalidateQueries({ queryKey: teamKeys.all });
        void queryClient.invalidateQueries({ queryKey: billingKeys.subscription });
      }
      if (listOpen) {
        return;
      }
      shown.current.push(notification.id);
      const { title, description, href, icon: Icon } = presentNotification(notification);
      toast(title, {
        id: notification.id,
        description,
        icon: <Icon className="size-4" />,
        action: {
          label: "Ver",
          onClick: () => {
            markAsRead(notification.id);
            router.push(href);
          },
        },
      });
    },
    refresh,
  );
  useRealtimeEvent(READ, refresh);
}
