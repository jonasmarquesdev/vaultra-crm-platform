"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { ArchiveIcon, ArchiveRestoreIcon, MoreHorizontalIcon, UserRoundIcon } from "lucide-react";
import Link from "next/link";
import { toast } from "sonner";

import { Button } from "@/components/ui/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { errorMessage } from "@/lib/api-client";
import type { ConversationSummary } from "@/types/api";

import { closeConversation, inboxKeys, reopenConversation, upsertConversation } from "../api";

/** "Ver lead" e encerrar ou reabrir: botões no painel largo, um menu no estreito (o painel é o `@container`). */
export function ConversationActions({ conversation }: { conversation: ConversationSummary }) {
  const queryClient = useQueryClient();
  const changeStatus = useMutation({
    mutationFn: (action: typeof closeConversation) => action(conversation.id),
    onSuccess: async (updated) => {
      upsertConversation(queryClient, updated);
      toast.success(
        updated.status === "CLOSED" ? "Conversa encerrada. Ela está na aba Resolvidas." : "Conversa reaberta.",
      );
      await queryClient.invalidateQueries({ queryKey: inboxKeys.counts });
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  const status =
    conversation.status === "OPEN"
      ? { label: "Encerrar", icon: ArchiveIcon, change: closeConversation }
      : { label: "Reabrir", icon: ArchiveRestoreIcon, change: reopenConversation };
  const { lead } = conversation;
  const leadHref = lead && `/leads?lead=${lead.id}`;

  return (
    <>
      <div className="hidden items-center gap-2 @xl:flex">
        {leadHref && (
          <Button asChild variant="outline">
            <Link href={leadHref} aria-label={`Ver lead ${lead.name}`} title={lead.name}>
              Ver lead
            </Link>
          </Button>
        )}
        <Button variant="outline" disabled={changeStatus.isPending} onClick={() => changeStatus.mutate(status.change)}>
          <status.icon />
          {status.label}
        </Button>
      </div>
      <DropdownMenu>
        <DropdownMenuTrigger asChild>
          <Button variant="outline" size="icon" className="@xl:hidden" aria-label="Ações da conversa">
            <MoreHorizontalIcon />
          </Button>
        </DropdownMenuTrigger>
        <DropdownMenuContent align="end">
          {leadHref && (
            <DropdownMenuItem asChild>
              <Link href={leadHref}>
                <UserRoundIcon />
                Ver lead
              </Link>
            </DropdownMenuItem>
          )}
          <DropdownMenuItem disabled={changeStatus.isPending} onSelect={() => changeStatus.mutate(status.change)}>
            <status.icon />
            {status.label}
          </DropdownMenuItem>
        </DropdownMenuContent>
      </DropdownMenu>
    </>
  );
}
