"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { CalendarCheckIcon, CheckIcon, PencilIcon, PlusIcon, RepeatIcon, RotateCcwIcon, UserIcon } from "lucide-react";
import { useMemo, useState } from "react";
import { toast } from "sonner";

import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { useSession } from "@/features/auth/session-context";
import { completeFollowUp, reopenFollowUp } from "@/features/follow-ups/api";
import { FollowUpFormDialog } from "@/features/follow-ups/components/follow-up-form-dialog";
import type { FollowUpDefaults } from "@/features/follow-ups/schemas";
import { errorMessage } from "@/lib/api-client";
import { formatDateTime } from "@/lib/format";
import { followUpKindLabels, recurrenceLabels } from "@/lib/labels";
import { cn } from "@/lib/utils";
import type { FollowUp, LeadRef } from "@/types/api";

import { invalidateCustomers, useLeadTasks } from "../api";

/** Pendentes primeiro (vencimento mais próximo no topo), depois as concluídas mais recentes. */
function sortTasks(tasks: FollowUp[]): FollowUp[] {
  return [...tasks].sort((a, b) => {
    if (a.status !== b.status) {
      return a.status === "PENDING" ? -1 : 1;
    }
    if (a.status === "PENDING") {
      return a.dueAt.localeCompare(b.dueAt);
    }
    return (b.completedAt ?? b.dueAt).localeCompare(a.completedAt ?? a.dueAt);
  });
}

/** Tarefas de acompanhamento do cliente (revisões, renovações, check-ins), com recorrência. */
export function CustomerTasks({ customer }: { customer: LeadRef }) {
  const { isAdmin } = useSession();
  const queryClient = useQueryClient();
  const { data: tasks, isPending } = useLeadTasks(customer.id);
  const [dialog, setDialog] = useState<{ followUp: FollowUp | null } | null>(null);

  // Estável entre renderizações: o diálogo reinicia o formulário quando os valores padrão mudam.
  const defaults = useMemo<FollowUpDefaults>(() => ({ lead: customer, kind: "REVIEW" }), [customer]);
  const sorted = useMemo(() => sortTasks(tasks ?? []), [tasks]);

  const toggleMutation = useMutation({
    mutationFn: (task: FollowUp) => (task.status === "PENDING" ? completeFollowUp(task.id) : reopenFollowUp(task.id)),
    onSuccess: async (updated) => {
      const next = updated.status === "DONE" && updated.recurrence !== "NONE" ? ". Próxima ocorrência agendada" : "";
      toast.success(updated.status === "DONE" ? `Tarefa concluída${next}` : "Tarefa reaberta");
      await invalidateCustomers(queryClient);
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-2">
        <p className="text-sm text-muted-foreground">Revisões, renovações e contatos periódicos.</p>
        <Button size="sm" onClick={() => setDialog({ followUp: null })}>
          <PlusIcon />
          Nova tarefa
        </Button>
      </div>

      {isPending ? (
        <div className="space-y-2">
          <Skeleton className="h-14 w-full" />
          <Skeleton className="h-14 w-full" />
        </div>
      ) : sorted.length === 0 ? (
        <div className="flex flex-col items-center gap-2 rounded-xl border border-dashed py-8 text-center text-sm text-muted-foreground">
          <CalendarCheckIcon className="size-5" />
          Nenhuma tarefa para este cliente.
        </div>
      ) : (
        <ul className="divide-y rounded-xl border">
          {sorted.map((task) => {
            const done = task.status === "DONE";
            return (
              <li key={task.id} className="flex items-start gap-3 p-3">
                <Button
                  variant={done ? "secondary" : "outline"}
                  size="icon-sm"
                  aria-label={done ? `Reabrir ${task.title}` : `Concluir ${task.title}`}
                  disabled={toggleMutation.isPending}
                  onClick={() => toggleMutation.mutate(task)}
                >
                  {done ? <RotateCcwIcon /> : <CheckIcon />}
                </Button>
                <div className="min-w-0 flex-1">
                  <p className={cn("text-sm", done ? "text-muted-foreground line-through" : "font-medium")}>
                    {task.title}
                  </p>
                  <p className="mt-0.5 flex flex-wrap items-center gap-1.5 text-xs text-muted-foreground">
                    <span className={cn("whitespace-nowrap", !done && task.overdue && "font-medium text-warning")}>
                      {done ? `Concluída em ${formatDateTime(task.completedAt)}` : formatDateTime(task.dueAt)}
                    </span>
                    {!done && task.overdue && <Badge variant="warning">Atrasada</Badge>}
                    {task.kind !== "FOLLOW_UP" && <Badge variant="info">{followUpKindLabels[task.kind]}</Badge>}
                    {task.recurrence !== "NONE" && (
                      <span className="flex items-center gap-1">
                        <RepeatIcon className="size-3" />
                        {recurrenceLabels[task.recurrence]}
                      </span>
                    )}
                    {isAdmin && (
                      <span className="flex items-center gap-1">
                        <UserIcon className="size-3" />
                        {task.assignee.name}
                      </span>
                    )}
                  </p>
                </div>
                <Button
                  variant="ghost"
                  size="icon-sm"
                  aria-label={`Editar ${task.title}`}
                  onClick={() => setDialog({ followUp: task })}
                >
                  <PencilIcon />
                </Button>
              </li>
            );
          })}
        </ul>
      )}

      <FollowUpFormDialog
        open={dialog !== null}
        onOpenChange={(open) => !open && setDialog(null)}
        followUp={dialog?.followUp}
        defaults={defaults}
        onSaved={() => void invalidateCustomers(queryClient)}
      />
    </div>
  );
}
