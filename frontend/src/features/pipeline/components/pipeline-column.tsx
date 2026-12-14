"use client";

import { useDroppable } from "@dnd-kit/core";
import { PlusIcon } from "lucide-react";

import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { formatCurrency } from "@/lib/format";
import { cn } from "@/lib/utils";
import type { Deal, Stage } from "@/types/api";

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
  onCreate: (stageId: string) => void;
  onOpen: (deal: Deal) => void;
};

export function PipelineColumn({ stage, deals, onCreate, onOpen }: PipelineColumnProps) {
  const { setNodeRef, isOver } = useDroppable({ id: stage.id });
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
        <Button
          variant="ghost"
          size="icon-sm"
          aria-label={`Nova oportunidade em ${stage.name}`}
          onClick={() => onCreate(stage.id)}
        >
          <PlusIcon />
        </Button>
      </header>
      <div className="flex min-h-32 flex-1 flex-col gap-2 overflow-y-auto p-2">
        {deals.map((deal) => (
          <DraggableDealCard key={deal.id} deal={deal} onOpen={onOpen} />
        ))}
        {deals.length === 0 && (
          <p className="py-6 text-center text-xs text-muted-foreground">Arraste oportunidades para cá</p>
        )}
      </div>
    </section>
  );
}
