"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";

import { PersonAvatar } from "@/components/person-avatar";
import { useSession } from "@/features/auth/session-context";
import { UserSelect } from "@/features/team/components/user-select";
import { errorMessage } from "@/lib/api-client";
import { cn } from "@/lib/utils";
import type { ConversationSummary } from "@/types/api";

import { assignConversation, upsertConversation } from "../api";

const UNASSIGNED = "Sem responsável";

/**
 * Responsável pela conversa. O administrador pode trocar; os demais só veem quem é. No painel estreito fica só o avatar,
 * para o cabeçalho caber em uma linha.
 */
export function ConversationAssignee({ conversation }: { conversation: ConversationSummary }) {
  const { isAdmin } = useSession();
  const queryClient = useQueryClient();
  const assign = useMutation({
    mutationFn: (assigneeId: string) => assignConversation(conversation.id, assigneeId),
    onSuccess: (updated) => {
      upsertConversation(queryClient, updated);
      toast.success(`${updated.assignee?.name} agora é responsável pela conversa${updated.lead ? " e pelo lead" : ""}.`);
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  if (!isAdmin) {
    const { assignee } = conversation;
    return (
      <div className="flex items-center gap-1.5 text-sm whitespace-nowrap" title="Responsável pela conversa">
        <span className="sr-only">Responsável: </span>
        <PersonAvatar name={assignee?.name} seed={assignee?.id} size="sm" />
        <span className={cn("@max-md:sr-only", !assignee && "text-muted-foreground")}>{assignee?.name ?? UNASSIGNED}</span>
      </div>
    );
  }
  return (
    <UserSelect
      value={(assign.isPending ? assign.variables : conversation.assignee?.id) ?? ""}
      onValueChange={(id) => assign.mutate(id)}
      current={conversation.assignee}
      placeholder={UNASSIGNED}
      disabled={assign.isPending}
      ariaLabel="Responsável pela conversa"
      className="max-w-full @max-md:[&_[data-slot=select-value]>span:last-child]:sr-only"
      withAvatar
    />
  );
}
