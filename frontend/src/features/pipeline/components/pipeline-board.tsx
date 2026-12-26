"use client";

import {
  DndContext,
  DragOverlay,
  KeyboardSensor,
  PointerSensor,
  useSensor,
  useSensors,
  type DragEndEvent,
  type DragStartEvent,
} from "@dnd-kit/core";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { KanbanSquareIcon, PlusIcon } from "lucide-react";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useMemo, useState } from "react";
import { toast } from "sonner";

import { ConfirmDialog } from "@/components/confirm-dialog";
import { EmptyState } from "@/components/empty-state";
import { PageHeader } from "@/components/page-header";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { useSession } from "@/features/auth/session-context";
import { InterestSelect } from "@/features/catalog/components/interest-select";
import { NO_INTEREST } from "@/features/catalog/constants";
import { UserSelect } from "@/features/team/components/user-select";
import { NO_USER } from "@/features/team/constants";
import { errorMessage } from "@/lib/api-client";
import { formatCount, formatCurrency } from "@/lib/format";
import type { Deal } from "@/types/api";

import { deleteDeal, moveDeal, pipelineKeys, useDeal, useDeals, useStages } from "../api";
import type { DealSort } from "../sort";
import { DealCardContent } from "./deal-card";
import { DealFormDialog } from "./deal-form-dialog";
import { showDealWon } from "./deal-won-toast";
import { PipelineColumn } from "./pipeline-column";

type MoveVariables = { deal: Deal; stageId: string };

const NO_DEALS: Deal[] = [];

export function PipelineBoard() {
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const { isAdmin } = useSession();
  const queryClient = useQueryClient();
  const [ownerFilter, setOwnerFilter] = useState(NO_USER);
  const ownerId = ownerFilter === NO_USER ? null : ownerFilter;
  const dealsKey = pipelineKeys.deals(ownerId);

  const [interestFilter, setInterestFilter] = useState(NO_INTEREST);
  // Fica aqui, e não na coluna, para sobreviver à troca de responsável, que desmonta o quadro enquanto carrega.
  const [sortByStage, setSortByStage] = useState<Record<string, DealSort>>({});

  const { data: stages, isPending: stagesPending } = useStages();
  const { data: allDeals, isPending: dealsPending } = useDeals(ownerId);
  // Filtro por interesse no cliente: o quadro já tem todas as oportunidades carregadas.
  const deals = useMemo(
    () =>
      interestFilter === NO_INTEREST
        ? allDeals
        : allDeals?.filter((deal) => deal.interest?.id === interestFilter),
    [allDeals, interestFilter],
  );

  // "?deal=<id>" (ex.: resultado da busca global) abre a oportunidade direto no formulário de edição.
  const linkedDealId = searchParams.get("deal");
  const { data: linkedDeal } = useDeal(linkedDealId);

  const [activeDeal, setActiveDeal] = useState<Deal | null>(null);
  const [dialog, setDialog] = useState<{ deal: Deal | null; stageId?: string } | null>(null);
  const [deleting, setDeleting] = useState<Deal | null>(null);

  const closeDialog = () => {
    setDialog(null);
    if (linkedDealId) {
      router.replace(pathname, { scroll: false });
    }
  };

  const sensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 6 } }),
    useSensor(KeyboardSensor),
  );

  const dealsByStage = useMemo(() => {
    const grouped = new Map<string, Deal[]>();
    for (const deal of deals ?? []) {
      grouped.set(deal.stageId, [...(grouped.get(deal.stageId) ?? []), deal]);
    }
    return grouped;
  }, [deals]);

  const pipelineSummary = useMemo(() => {
    const openStages = new Set((stages ?? []).filter((stage) => stage.type === "OPEN").map((stage) => stage.id));
    const open = (deals ?? []).filter((deal) => openStages.has(deal.stageId));
    const total = open.reduce((sum, deal) => sum + deal.value, 0);
    const count = formatCount(open.length, "oportunidade em aberto", "oportunidades em aberto");
    return `${count} · ${formatCurrency(total)} em pipeline`;
  }, [deals, stages]);

  /** Atualização otimista: move o card na hora e desfaz se a API recusar. */
  const moveMutation = useMutation({
    mutationFn: ({ deal, stageId }: MoveVariables) => moveDeal(deal.id, stageId),
    onMutate: async ({ deal, stageId }) => {
      await queryClient.cancelQueries({ queryKey: dealsKey });
      const previous = queryClient.getQueryData<Deal[]>(dealsKey);
      queryClient.setQueryData<Deal[]>(dealsKey, (current) =>
        current?.map((item) =>
          // Mover é uma mudança: o card já entra como o mais recente da coluna, sem pular depois da resposta.
          item.id === deal.id ? { ...item, stageId, updatedAt: new Date().toISOString() } : item,
        ),
      );
      return { previous };
    },
    onError: (error, _variables, context) => {
      if (context?.previous) {
        queryClient.setQueryData(dealsKey, context.previous);
      }
      toast.error(`Não foi possível mover: ${errorMessage(error)}`);
    },
    onSuccess: (updated) => {
      queryClient.setQueryData<Deal[]>(dealsKey, (current) =>
        current?.map((item) => (item.id === updated.id ? updated : item)),
      );
      const stage = stages?.find((item) => item.id === updated.stageId);
      if (stage?.type === "WON") {
        showDealWon(updated);
      }
    },
  });

  const removeMutation = useMutation({
    mutationFn: (deal: Deal) => deleteDeal(deal.id),
    onSuccess: async () => {
      toast.success("Oportunidade excluída");
      setDeleting(null);
      closeDialog();
      await queryClient.invalidateQueries({ queryKey: pipelineKeys.allDeals });
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  const filtered = ownerId !== null || interestFilter !== NO_INTEREST;

  function handleDragStart(event: DragStartEvent) {
    setActiveDeal(deals?.find((deal) => deal.id === event.active.id) ?? null);
  }

  function handleDragEnd(event: DragEndEvent) {
    setActiveDeal(null);
    const deal = deals?.find((item) => item.id === event.active.id);
    const targetStageId = event.over?.id;
    if (!deal || typeof targetStageId !== "string" || targetStageId === deal.stageId) {
      return;
    }
    moveMutation.mutate({ deal, stageId: targetStageId });
  }

  const loading = stagesPending || dealsPending;

  return (
    <>
      <PageHeader
        title="Funil de vendas"
        description={loading ? "Carregando..." : `${pipelineSummary}${filtered ? " (filtrado)" : ""}`}
        actions={
          <>
            <InterestSelect
              mode="filter"
              ariaLabel="Filtrar por interesse"
              className="w-52"
              value={interestFilter}
              onValueChange={setInterestFilter}
              emptyLabel="Todos os interesses"
            />
            {isAdmin && (
              <UserSelect
                mode="filter"
                ariaLabel="Filtrar por responsável"
                className="w-52"
                value={ownerFilter}
                onValueChange={setOwnerFilter}
                emptyLabel="Todos os consultores"
              />
            )}
            <Button onClick={() => setDialog({ deal: null })} disabled={!stages?.length}>
              <PlusIcon />
              Nova oportunidade
            </Button>
          </>
        }
      />

      {loading ? (
        <div className="flex gap-4 overflow-x-auto pb-4">
          {Array.from({ length: 5 }, (_, index) => (
            <Skeleton key={index} className="h-96 w-72 shrink-0 rounded-xl" />
          ))}
        </div>
      ) : !stages?.length ? (
        <EmptyState icon={KanbanSquareIcon} title="Funil sem etapas" description="Nenhuma etapa configurada." />
      ) : (
        <DndContext
          sensors={sensors}
          onDragStart={handleDragStart}
          onDragEnd={handleDragEnd}
          onDragCancel={() => setActiveDeal(null)}
        >
          <div className="flex min-h-[60svh] gap-4 overflow-x-auto pb-4">
            {stages.map((stage) => (
              <PipelineColumn
                key={stage.id}
                stage={stage}
                deals={dealsByStage.get(stage.id) ?? NO_DEALS}
                sort={sortByStage[stage.id] ?? "RECENT"}
                onSortChange={(stageId, sort) => setSortByStage((current) => ({ ...current, [stageId]: sort }))}
                onCreate={(stageId) => setDialog({ deal: null, stageId })}
                onOpen={(deal) => setDialog({ deal })}
              />
            ))}
          </div>
          <DragOverlay>{activeDeal ? <DealCardContent deal={activeDeal} overlay /> : null}</DragOverlay>
        </DndContext>
      )}

      {stages && (
        <DealFormDialog
          open={dialog !== null || linkedDeal !== undefined}
          onOpenChange={(open) => !open && closeDialog()}
          stages={stages}
          deal={linkedDeal ?? dialog?.deal}
          defaultStageId={dialog?.stageId}
          onDelete={setDeleting}
        />
      )}

      <ConfirmDialog
        open={deleting !== null}
        onOpenChange={(open) => !open && setDeleting(null)}
        title="Excluir oportunidade?"
        description={
          <>
            A oportunidade <strong>{deleting?.title}</strong> será excluída. Esta ação não pode ser desfeita.
          </>
        }
        pending={removeMutation.isPending}
        onConfirm={() => deleting && removeMutation.mutate(deleting)}
      />

      <p className="mt-2 text-xs text-muted-foreground">
        Dica: arraste os cards entre as colunas para mover a oportunidade de etapa; clique para editar.
      </p>
    </>
  );
}
