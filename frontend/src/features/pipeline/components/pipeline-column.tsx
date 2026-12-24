"use client";

import { useDroppable } from "@dnd-kit/core";
import { EllipsisIcon, PlusIcon } from "lucide-react";
import { useMemo } from "react";

import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuRadioGroup,
  DropdownMenuRadioItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { formatCurrency } from "@/lib/format";
import { cn } from "@/lib/utils";
import type { Deal, Stage } from "@/types/api";

import { sortDeals, type DealSort } from "../sort";
import { DraggableDealCard } from "./deal-card";

// Mesma ordem das séries dos gráficos: em aberto, ganhos (ouro), perdidos.
const ACCENT: Record<Stage["type"], string> = {
  OPEN: "bg-chart-1",
  WON: "bg-chart-2",
  LOST: "bg-chart-3",
};

type PipelineColumnProps = {
  stage: Stage;
  deals: Deal[];
  sort: DealSort;
  onSortChange: (stageId: string, sort: DealSort) => void;
  onCreate: (stageId: string) => void;
  onOpen: (deal: Deal) => void;
};

export function PipelineColumn({ stage, deals, sort, onSortChange, onCreate, onOpen }: PipelineColumnProps) {
  const { setNodeRef, isOver } = useDroppable({ id: stage.id });
  const sortedDeals = useMemo(() => sortDeals(deals, sort), [deals, sort]);
  const total = deals.reduce((sum, deal) => sum + deal.value, 0);

  return (
    <section
      ref={setNodeRef}
      aria-label={`Etapa ${stage.name}`}
      className={cn(
        "flex w-72 shrink-0 flex-col rounded-xl border bg-muted/40 transition-colors",
        isOver && "border-primary/50 bg-primary/5",
      )}
    >
      <header className="flex items-center justify-between gap-2 border-b px-3 py-2.5">
        <div className="min-w-0">
          <div className="flex items-center gap-2">
            <span className={cn("size-2 rounded-full", ACCENT[stage.type])} />
            <h3 className="truncate text-sm font-semibold">{stage.name}</h3>
            <Badge variant="secondary" className="tabular-nums">
              {deals.length}
            </Badge>
          </div>
          <p className="mt-0.5 text-xs text-muted-foreground tabular-nums">{formatCurrency(total)}</p>
        </div>
        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <Button variant="ghost" size="icon-sm" aria-label={`Opções da etapa ${stage.name}`}>
              <EllipsisIcon />
            </Button>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end" className="w-64">
            <DropdownMenuItem onSelect={() => onCreate(stage.id)}>
              <PlusIcon />
              Nova oportunidade nesta etapa
            </DropdownMenuItem>
            <DropdownMenuSeparator />
            <DropdownMenuLabel>Ordenar por</DropdownMenuLabel>
            <DropdownMenuRadioGroup value={sort} onValueChange={(value) => onSortChange(stage.id, value as DealSort)}>
              <DropdownMenuRadioItem value="RECENT">Mais recentes</DropdownMenuRadioItem>
              <DropdownMenuRadioItem value="VALUE">Maior valor</DropdownMenuRadioItem>
            </DropdownMenuRadioGroup>
          </DropdownMenuContent>
        </DropdownMenu>
      </header>
      <div className="flex min-h-32 flex-1 flex-col gap-2 overflow-y-auto p-2">
        {sortedDeals.map((deal) => (
          <DraggableDealCard key={deal.id} deal={deal} onOpen={onOpen} />
        ))}
        {deals.length === 0 && (
          <p className="py-6 text-center text-xs text-muted-foreground">Arraste oportunidades para cá</p>
        )}
      </div>
    </section>
  );
}
