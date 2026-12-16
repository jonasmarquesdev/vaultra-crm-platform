"use client";

import { useDraggable } from "@dnd-kit/core";
import { CSS } from "@dnd-kit/utilities";
import { CalendarIcon, GripVerticalIcon, TagIcon, UserIcon } from "lucide-react";
import type { ComponentProps } from "react";

import { Card } from "@/components/ui/card";
import { formatCurrency, formatDate } from "@/lib/format";
import { cn } from "@/lib/utils";
import type { Deal } from "@/types/api";

type DealCardContentProps = {
  deal: Deal;
  dragging?: boolean;
  overlay?: boolean;
} & ComponentProps<typeof Card>;

/** Visual do card; reutilizado no DragOverlay. */
export function DealCardContent({ deal, dragging, overlay, className, ...props }: DealCardContentProps) {
  return (
    <Card
      className={cn(
        "gap-2 p-3 text-sm shadow-xs transition-shadow",
        dragging && "opacity-40",
        overlay && "rotate-1 shadow-lg ring-2 ring-primary/30",
        className,
      )}
      {...props}
    >
      <div className="flex items-start justify-between gap-2">
        <p className="leading-snug font-medium">{deal.title}</p>
        <GripVerticalIcon className="mt-0.5 size-4 shrink-0 text-muted-foreground" />
      </div>
      <p className="font-semibold tabular-nums">{formatCurrency(deal.value)}</p>
      <div className="grid gap-1 text-xs text-muted-foreground">
        <span className="truncate">{deal.lead.name}</span>
        {deal.interest && (
          <span className="flex items-center gap-1 truncate">
            <TagIcon className="size-3 shrink-0" />
            <span className="truncate">{deal.interest.name}</span>
          </span>
        )}
        <span className="flex items-center gap-3">
          {deal.owner && (
            <span className="flex items-center gap-1 truncate">
              <UserIcon className="size-3" />
              {deal.owner.name}
            </span>
          )}
          {deal.expectedCloseDate && (
            <span className="flex items-center gap-1">
              <CalendarIcon className="size-3" />
              {formatDate(deal.expectedCloseDate)}
            </span>
          )}
        </span>
      </div>
    </Card>
  );
}

export function DraggableDealCard({ deal, onOpen }: { deal: Deal; onOpen: (deal: Deal) => void }) {
  const { attributes, listeners, setNodeRef, transform, isDragging } = useDraggable({
    id: deal.id,
    data: { stageId: deal.stageId },
  });

  return (
    <DealCardContent
      ref={setNodeRef}
      deal={deal}
      dragging={isDragging}
      style={{ transform: CSS.Translate.toString(transform) }}
      className="cursor-grab touch-none active:cursor-grabbing"
      onClick={() => onOpen(deal)}
      {...attributes}
      {...listeners}
    />
  );
}
