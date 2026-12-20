"use client";

import { BellIcon } from "lucide-react";
import Link from "next/link";
import { useState } from "react";

import { Button } from "@/components/ui/button";
import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover";
import { Skeleton } from "@/components/ui/skeleton";
import { errorMessage } from "@/lib/api-client";
import { formatCount, formatDateTime, formatRelative } from "@/lib/format";
import { cn } from "@/lib/utils";
import type { AppNotification } from "@/types/api";

import { useMarkAsRead, useNotifications, useUnreadNotifications } from "../api";
import { presentNotification } from "../presentation";
import { useNotificationsRealtime } from "../use-notifications-realtime";

function NotificationItem({ notification, onOpen }: { notification: AppNotification; onOpen: () => void }) {
  const { title, description, href, icon: Icon, className } = presentNotification(notification);
  return (
    <li>
      <Link
        href={href}
        onClick={onOpen}
        className="flex gap-3 px-4 py-3 outline-none hover:bg-muted focus-visible:bg-muted"
      >
        <span className={cn("flex size-8 shrink-0 items-center justify-center rounded-full", className)}>
          <Icon className="size-4" />
        </span>
        <span className="grid min-w-0 flex-1 gap-0.5">
          <span className={cn("text-sm", !notification.read && "font-medium")}>
            {title}
            {!notification.read && <span className="sr-only"> (não lida)</span>}
          </span>
          {description && <span className="line-clamp-2 text-sm text-muted-foreground">{description}</span>}
          <time
            dateTime={notification.occurredAt}
            title={formatDateTime(notification.occurredAt)}
            className="text-xs text-muted-foreground"
          >
            {formatRelative(notification.occurredAt)}
          </time>
        </span>
        {!notification.read && <span aria-hidden className="mt-1.5 size-2 shrink-0 rounded-full bg-sidebar-primary" />}
      </Link>
    </li>
  );
}

function NotificationList({ onOpen }: { onOpen: (notification: AppNotification) => void }) {
  const { data, error, isPending, hasNextPage, isFetchingNextPage, fetchNextPage } = useNotifications();

  if (isPending) {
    return (
      <div className="space-y-3 p-4">
        {Array.from({ length: 3 }, (_, index) => (
          <Skeleton key={index} className="h-12 w-full" />
        ))}
      </div>
    );
  }
  if (error && !data) {
    return <p className="px-4 py-8 text-center text-sm text-muted-foreground">{errorMessage(error)}</p>;
  }

  const notifications = data.pages.flatMap((page) => page.content);
  if (notifications.length === 0) {
    return (
      <p className="px-4 py-8 text-center text-sm text-muted-foreground">
        Nenhuma notificação. Leads novos, tarefas no prazo e conversas aparecem aqui.
      </p>
    );
  }
  return (
    <div className="max-h-[min(26rem,70svh)] overflow-y-auto">
      <ul className="divide-y">
        {notifications.map((notification) => (
          <NotificationItem key={notification.id} notification={notification} onOpen={() => onOpen(notification)} />
        ))}
      </ul>
      {hasNextPage && (
        <div className="border-t p-2">
          <Button
            variant="ghost"
            size="sm"
            className="w-full"
            disabled={isFetchingNextPage}
            onClick={() => void fetchNextPage()}
          >
            {isFetchingNextPage ? "Carregando..." : "Carregar anteriores"}
          </Button>
        </div>
      )}
    </div>
  );
}

/** Sino do topo: ponto enquanto houver notificação não lida e, ao clicar, o histórico dos últimos 90 dias. */
export function NotificationBell() {
  const [open, setOpen] = useState(false);
  useNotificationsRealtime(open);
  const { data } = useUnreadNotifications();
  const { mutate: markAsRead, isPending: marking } = useMarkAsRead();
  const unread = data?.unread ?? 0;

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button
          variant="ghost"
          size="icon"
          className="relative text-muted-foreground"
          aria-label={unread > 0 ? `Notificações, ${formatCount(unread, "não lida", "não lidas")}` : "Notificações"}
        >
          <BellIcon />
          {unread > 0 && (
            <span
              aria-hidden
              className="absolute top-1 right-1 size-2 rounded-full bg-sidebar-primary ring-2 ring-background"
            />
          )}
        </Button>
      </PopoverTrigger>
      <PopoverContent align="end" aria-label="Notificações" className="w-96 max-w-[calc(100vw-2rem)] gap-0 p-0">
        <div className="flex h-11 items-center justify-between border-b pr-2 pl-4">
          <p className="font-medium">Notificações</p>
          {unread > 0 && (
            <Button variant="ghost" size="sm" disabled={marking} onClick={() => markAsRead(null)}>
              Marcar todas como lidas
            </Button>
          )}
        </div>
        <NotificationList
          onOpen={(notification) => {
            setOpen(false);
            if (!notification.read) {
              markAsRead(notification.id);
            }
          }}
        />
      </PopoverContent>
    </Popover>
  );
}
