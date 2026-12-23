"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { PlusIcon, UsersIcon } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";

import { EmptyState } from "@/components/empty-state";
import { PageHeader } from "@/components/page-header";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Skeleton } from "@/components/ui/skeleton";
import { Switch } from "@/components/ui/switch";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { useSession } from "@/features/auth/session-context";
import { useSubscription } from "@/features/billing/api";
import { errorMessage } from "@/lib/api-client";
import { formatDateTime } from "@/lib/format";
import { roleLabels, roles } from "@/lib/labels";
import type { Member, Role, UpdateMemberRequest } from "@/types/api";

import { teamKeys, updateMember, useMembers } from "../api";
import { JobTitleEditor } from "./job-title-editor";
import { MemberFormDialog } from "./member-form-dialog";

type UpdateVariables = { member: Member; changes: UpdateMemberRequest };

export function TeamView() {
  const { me } = useSession();
  const queryClient = useQueryClient();
  const { data: members, isPending } = useMembers();
  const { data: subscription } = useSubscription();
  const [creating, setCreating] = useState(false);

  const updateMutation = useMutation({
    mutationFn: ({ member, changes }: UpdateVariables) => updateMember(member.id, changes),
    onSuccess: async (updated) => {
      toast.success(`${updated.name} atualizado(a)`);
      await queryClient.invalidateQueries({ queryKey: teamKeys.all });
      await queryClient.invalidateQueries({ queryKey: ["billing"] });
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  const seatsInfo = subscription
    ? `${subscription.seatsUsed} de ${subscription.seatLimit} assentos em uso`
    : "Membros e perfis de acesso.";
  const seatsFull = subscription ? subscription.seatsUsed >= subscription.seatLimit : false;

  return (
    <>
      <PageHeader
        title="Equipe"
        description={seatsInfo}
        actions={
          <Button onClick={() => setCreating(true)} disabled={seatsFull}>
            <PlusIcon />
            Novo membro
          </Button>
        }
      />
      {seatsFull && (
        <p className="mb-4 text-sm text-muted-foreground">
          Todos os assentos estão em uso. Aumente a quantidade em Configurações › Assinatura.
        </p>
      )}

      {isPending ? (
        <Skeleton className="h-64 w-full rounded-xl" />
      ) : !members?.length ? (
        <EmptyState icon={UsersIcon} title="Nenhum membro" />
      ) : (
        <div className="overflow-hidden rounded-xl border">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Nome</TableHead>
                <TableHead>Cargo</TableHead>
                <TableHead>Perfil</TableHead>
                <TableHead>Último acesso</TableHead>
                <TableHead className="pr-4 text-right">Ativo</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {members.map((member) => {
                const isSelf = member.id === me.id;
                return (
                  <TableRow key={member.id} className={member.active ? undefined : "opacity-60"}>
                    <TableCell>
                      <p className="font-medium">
                        {member.name} {isSelf && <Badge variant="secondary">Você</Badge>}
                      </p>
                      <p className="text-xs text-muted-foreground">{member.email}</p>
                    </TableCell>
                    <TableCell>
                      <JobTitleEditor member={member} />
                    </TableCell>
                    <TableCell>
                      <Select
                        value={member.role}
                        disabled={isSelf || updateMutation.isPending}
                        onValueChange={(role) => updateMutation.mutate({ member, changes: { role: role as Role } })}
                      >
                        <SelectTrigger className="w-40" aria-label={`Perfil de ${member.name}`}>
                          <SelectValue />
                        </SelectTrigger>
                        <SelectContent>
                          {roles.map((role) => (
                            <SelectItem key={role} value={role}>
                              {roleLabels[role]}
                            </SelectItem>
                          ))}
                        </SelectContent>
                      </Select>
                    </TableCell>
                    <TableCell className="text-muted-foreground">
                      {member.lastLoginAt ? formatDateTime(member.lastLoginAt) : "Nunca acessou"}
                    </TableCell>
                    <TableCell className="pr-4 text-right">
                      <Switch
                        checked={member.active}
                        disabled={isSelf || updateMutation.isPending}
                        aria-label={member.active ? `Desativar ${member.name}` : `Ativar ${member.name}`}
                        onCheckedChange={(active) => updateMutation.mutate({ member, changes: { active } })}
                      />
                    </TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>
        </div>
      )}

      <MemberFormDialog open={creating} onOpenChange={setCreating} />
    </>
  );
}
