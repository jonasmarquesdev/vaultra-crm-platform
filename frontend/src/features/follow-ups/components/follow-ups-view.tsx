"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import {
  CalendarCheckIcon,
  CheckIcon,
  MoreHorizontalIcon,
  PencilIcon,
  PlusIcon,
  RepeatIcon,
  RotateCcwIcon,
  Trash2Icon,
} from "lucide-react";
import Link from "next/link";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useState } from "react";
import { toast } from "sonner";

import { ConfirmDialog } from "@/components/confirm-dialog";
import { EmptyState } from "@/components/empty-state";
import { PageHeader } from "@/components/page-header";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { useSession } from "@/features/auth/session-context";
import { UserSelect } from "@/features/team/components/user-select";
import { NO_USER } from "@/features/team/constants";
import { errorMessage } from "@/lib/api-client";
import { formatDateTime } from "@/lib/format";
import { followUpKindLabels, recurrenceLabels } from "@/lib/labels";
import type { FollowUp, FollowUpFilter } from "@/types/api";

import { completeFollowUp, deleteFollowUp, followUpKeys, reopenFollowUp, useFollowUps } from "../api";
import { FollowUpFormDialog } from "./follow-up-form-dialog";

const TABS: { value: FollowUpFilter; label: string; empty: string }[] = [
  { value: "TODAY", label: "Hoje", empty: "Nenhuma tarefa pendente para hoje." },
  { value: "OVERDUE", label: "Atrasados", empty: "Nenhuma tarefa atrasada." },
  { value: "UPCOMING", label: "Próximos", empty: "Nenhuma tarefa agendada." },
  { value: "DONE", label: "Concluídos", empty: "Nenhuma tarefa concluída ainda." },
];

const DEFAULT_FILTER: FollowUpFilter = "TODAY";

export function FollowUpsView() {
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const { isAdmin } = useSession();
  const queryClient = useQueryClient();
  // A aba fica na URL para a notificação de tarefa no prazo abrir direto em "Atrasados".
  const filter = TABS.find((tab) => tab.value === searchParams.get("filter"))?.value ?? DEFAULT_FILTER;
  const setFilter = (value: string) =>
    router.replace(value === DEFAULT_FILTER ? pathname : `${pathname}?filter=${value}`, { scroll: false });
  const [assignee, setAssignee] = useState(NO_USER);
  const [dialog, setDialog] = useState<{ followUp: FollowUp | null } | null>(null);
  const [deleting, setDeleting] = useState<FollowUp | null>(null);

  const { data: followUps, isPending } = useFollowUps(filter, assignee === NO_USER ? null : assignee);

  const invalidate = () => queryClient.invalidateQueries({ queryKey: followUpKeys.all });

  const toggleMutation = useMutation({
    mutationFn: (followUp: FollowUp) =>
      followUp.status === "PENDING" ? completeFollowUp(followUp.id) : reopenFollowUp(followUp.id),
    onSuccess: async (updated) => {
      const next = updated.status === "DONE" && updated.recurrence !== "NONE" ? ". Próxima ocorrência agendada" : "";
      toast.success(updated.status === "DONE" ? `Tarefa concluída${next}` : "Tarefa reaberta");
      await invalidate();
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  const removeMutation = useMutation({
    mutationFn: (followUp: FollowUp) => deleteFollowUp(followUp.id),
    onSuccess: async () => {
      toast.success("Tarefa excluída");
      setDeleting(null);
      await invalidate();
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  const emptyMessage = TABS.find((tab) => tab.value === filter)?.empty ?? "";

  return (
    <>
      <PageHeader
        title="Follow-ups"
        description="Tarefas e lembretes de contato com leads, oportunidades e clientes."
        actions={
          <>
            {isAdmin && (
              <UserSelect
                mode="filter"
                ariaLabel="Filtrar por responsável"
                className="w-52"
                value={assignee}
                onValueChange={setAssignee}
                emptyLabel="Toda a equipe"
              />
            )}
            <Button onClick={() => setDialog({ followUp: null })}>
              <PlusIcon />
              Nova tarefa
            </Button>
          </>
        }
      />

      <Tabs value={filter} onValueChange={setFilter} className="mb-4">
        <TabsList>
          {TABS.map((tab) => (
            <TabsTrigger key={tab.value} value={tab.value}>
              {tab.label}
            </TabsTrigger>
          ))}
        </TabsList>
      </Tabs>

      {isPending ? (
        <Skeleton className="h-64 w-full rounded-xl" />
      ) : !followUps?.length ? (
        <EmptyState icon={CalendarCheckIcon} title={emptyMessage} />
      ) : (
        <div className="overflow-hidden rounded-xl border">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead className="w-12">
                  <span className="sr-only">Concluir</span>
                </TableHead>
                <TableHead>Tarefa</TableHead>
                <TableHead>Quando</TableHead>
                <TableHead>Lead / oportunidade</TableHead>
                {isAdmin && <TableHead>Responsável</TableHead>}
                <TableHead className="w-12">
                  <span className="sr-only">Ações</span>
                </TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {followUps.map((followUp) => (
                <TableRow key={followUp.id}>
                  <TableCell>
                    <Button
                      variant={followUp.status === "DONE" ? "secondary" : "outline"}
                      size="icon-sm"
                      aria-label={followUp.status === "DONE" ? "Reabrir" : "Concluir"}
                      disabled={toggleMutation.isPending}
                      onClick={() => toggleMutation.mutate(followUp)}
                    >
                      {followUp.status === "DONE" ? <RotateCcwIcon /> : <CheckIcon />}
                    </Button>
                  </TableCell>
                  <TableCell>
                    <p className={followUp.status === "DONE" ? "text-muted-foreground line-through" : "font-medium"}>
                      {followUp.title}
                    </p>
                    {(followUp.kind !== "FOLLOW_UP" || followUp.recurrence !== "NONE") && (
                      <p className="mt-0.5 flex flex-wrap items-center gap-1.5">
                        {followUp.kind !== "FOLLOW_UP" && (
                          <Badge variant="info">{followUpKindLabels[followUp.kind]}</Badge>
                        )}
                        {followUp.recurrence !== "NONE" && (
                          <span className="flex items-center gap-1 text-xs text-muted-foreground">
                            <RepeatIcon className="size-3" />
                            {recurrenceLabels[followUp.recurrence]}
                          </span>
                        )}
                      </p>
                    )}
                    {followUp.description && (
                      <p className="line-clamp-1 text-xs text-muted-foreground">{followUp.description}</p>
                    )}
                  </TableCell>
                  <TableCell className="whitespace-nowrap">
                    <span className="flex items-center gap-2">
                      {formatDateTime(followUp.dueAt)}
                      {followUp.overdue && <Badge variant="warning">Atrasado</Badge>}
                    </span>
                  </TableCell>
                  <TableCell>
                    {followUp.lead ? (
                      <Link href={`/leads?lead=${followUp.lead.id}`} className="underline-offset-4 hover:underline">
                        {followUp.lead.name}
                      </Link>
                    ) : (
                      <span className="text-muted-foreground">—</span>
                    )}
                    {followUp.deal && <p className="text-xs text-muted-foreground">{followUp.deal.title}</p>}
                  </TableCell>
                  {isAdmin && <TableCell>{followUp.assignee.name}</TableCell>}
                  <TableCell>
                    <DropdownMenu>
                      <DropdownMenuTrigger asChild>
                        <Button variant="ghost" size="icon-sm" aria-label="Ações">
                          <MoreHorizontalIcon />
                        </Button>
                      </DropdownMenuTrigger>
                      <DropdownMenuContent align="end">
                        <DropdownMenuItem onSelect={() => setDialog({ followUp })}>
                          <PencilIcon />
                          Editar
                        </DropdownMenuItem>
                        <DropdownMenuSeparator />
                        <DropdownMenuItem variant="destructive" onSelect={() => setDeleting(followUp)}>
                          <Trash2Icon />
                          Excluir
                        </DropdownMenuItem>
                      </DropdownMenuContent>
                    </DropdownMenu>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </div>
      )}

      <FollowUpFormDialog
        open={dialog !== null}
        onOpenChange={(open) => !open && setDialog(null)}
        followUp={dialog?.followUp}
      />

      <ConfirmDialog
        open={deleting !== null}
        onOpenChange={(open) => !open && setDeleting(null)}
        title="Excluir tarefa?"
        description={
          <>
            A tarefa <strong>{deleting?.title}</strong> será excluída.
          </>
        }
        pending={removeMutation.isPending}
        onConfirm={() => deleting && removeMutation.mutate(deleting)}
      />
    </>
  );
}
