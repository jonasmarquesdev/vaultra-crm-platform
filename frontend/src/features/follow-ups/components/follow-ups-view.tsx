"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import {
  CalendarCheckIcon,
  CheckIcon,
  MoreHorizontalIcon,
  PencilIcon,
  PlusIcon,
  RotateCcwIcon,
  Trash2Icon,
} from "lucide-react";
import Link from "next/link";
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
import type { FollowUp, FollowUpFilter } from "@/types/api";

import { completeFollowUp, deleteFollowUp, followUpKeys, reopenFollowUp, useFollowUps } from "../api";
import { FollowUpFormDialog } from "./follow-up-form-dialog";

const TABS: { value: FollowUpFilter; label: string; empty: string }[] = [
  { value: "TODAY", label: "Hoje", empty: "Nenhum follow-up pendente para hoje." },
  { value: "OVERDUE", label: "Atrasados", empty: "Nenhum follow-up atrasado. 👏" },
  { value: "UPCOMING", label: "Próximos", empty: "Nenhum follow-up agendado." },
  { value: "DONE", label: "Concluídos", empty: "Nenhum follow-up concluído ainda." },
];

export function FollowUpsView() {
  const { isAdmin } = useSession();
  const queryClient = useQueryClient();
  const [filter, setFilter] = useState<FollowUpFilter>("TODAY");
  const [assignee, setAssignee] = useState(NO_USER);
  const [dialog, setDialog] = useState<{ followUp: FollowUp | null } | null>(null);
  const [deleting, setDeleting] = useState<FollowUp | null>(null);

  const { data: followUps, isPending } = useFollowUps(filter, assignee === NO_USER ? null : assignee);

  const invalidate = () => queryClient.invalidateQueries({ queryKey: followUpKeys.all });

  const toggleMutation = useMutation({
    mutationFn: (followUp: FollowUp) =>
      followUp.status === "PENDING" ? completeFollowUp(followUp.id) : reopenFollowUp(followUp.id),
    onSuccess: async (updated) => {
      toast.success(updated.status === "DONE" ? "Follow-up concluído" : "Follow-up reaberto");
      await invalidate();
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  const removeMutation = useMutation({
    mutationFn: (followUp: FollowUp) => deleteFollowUp(followUp.id),
    onSuccess: async () => {
      toast.success("Follow-up excluído");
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
        description="Tarefas e lembretes de contato com leads e oportunidades."
        actions={
          <>
            {isAdmin && (
              <UserSelect className="w-52" value={assignee} onValueChange={setAssignee} emptyLabel="Toda a equipe" />
            )}
            <Button onClick={() => setDialog({ followUp: null })}>
              <PlusIcon />
              Novo follow-up
            </Button>
          </>
        }
      />

      <Tabs value={filter} onValueChange={(value) => setFilter(value as FollowUpFilter)} className="mb-4">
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
                    {followUp.description && (
                      <p className="line-clamp-1 text-xs text-muted-foreground">{followUp.description}</p>
                    )}
                  </TableCell>
                  <TableCell className="whitespace-nowrap">
                    <span className="flex items-center gap-2">
                      {formatDateTime(followUp.dueAt)}
                      {followUp.overdue && <Badge variant="destructive">Atrasado</Badge>}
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
        title="Excluir follow-up?"
        description={
          <>
            O follow-up <strong>{deleting?.title}</strong> será excluído.
          </>
        }
        pending={removeMutation.isPending}
        onConfirm={() => deleting && removeMutation.mutate(deleting)}
      />
    </>
  );
}
