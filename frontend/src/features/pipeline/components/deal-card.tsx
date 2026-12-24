"use client";

import { useDraggable } from "@dnd-kit/core";
import { CSS } from "@dnd-kit/utilities";
import { CalendarIcon, ClockIcon, TagIcon, UserRoundIcon } from "lucide-react";
import type { ComponentProps } from "react";

import { PersonAvatar } from "@/components/person-avatar";
import { Badge } from "@/components/ui/badge";
import { Card } from "@/components/ui/card";
import { formatCurrency, formatDate, formatDateTime, formatDaysAgo, isPastDay } from "@/lib/format";
import { cn } from "@/lib/utils";
import type { Deal } from "@/types/api";

type DealCardContentProps = {
  deal: Deal;
  dragging?: boolean;
  overlay?: boolean;
} & ComponentProps<typeof Card>;

/** Visual do card; reutilizado no DragOverlay. */
export function DealCardContent({ deal, dragging, overlay, className, ...props }: DealCardContentProps) {
  const { title, value, lead, interest, owner, expectedCloseDate, closedAt, updatedAt } = deal;
  // Negócio fechado não atrasa, mesmo que tenha fechado depois da previsão.
  const overdue = expectedCloseDate !== null && closedAt === null && isPastDay(expectedCloseDate);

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
      <div className="grid gap-1">
        <p className="leading-snug font-medium">{title}</p>
        <p className="flex min-w-0 items-center gap-1.5 text-xs text-muted-foreground">
          <UserRoundIcon className="size-3.5 shrink-0" />
          <span className="truncate">{lead.name}</span>
        </p>
        {interest && (
          <p className="flex min-w-0 items-center gap-1.5 text-xs font-medium text-primary">
            <TagIcon className="size-3.5 shrink-0" />
            <span className="truncate">{interest.name}</span>
          </p>
        )}
      </div>
      <p className="text-base font-semibold tabular-nums">{formatCurrency(value)}</p>
      {overdue && (
        <Badge variant="warning">
          <CalendarIcon data-icon="inline-start" />
          Previsão vencida: {formatDate(expectedCloseDate)}
        </Badge>
      )}
      <div className="flex items-center justify-between gap-2 text-xs text-muted-foreground">
        <span className="flex min-w-0 items-center gap-1.5" title={owner?.name}>
          <PersonAvatar name={owner?.name} seed={owner?.id} size="sm" />
          <span className="truncate">{owner ? owner.name.split(/\s+/)[0] : "Sem responsável"}</span>
        </span>
        <time
          dateTime={updatedAt}
          title={`Última mudança em ${formatDateTime(updatedAt)}`}
          className="flex shrink-0 items-center gap-1"
        >
          <ClockIcon className="size-3.5" />
          {formatDaysAgo(updatedAt)}
        </time>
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
