import { Badge } from "@/components/ui/badge";
import { leadStatusLabels } from "@/lib/labels";
import { cn } from "@/lib/utils";
import type { LeadStatus } from "@/types/api";

const STYLES: Record<LeadStatus, string> = {
  NEW: "bg-sky-100 text-sky-800 dark:bg-sky-950 dark:text-sky-200",
  CONTACTED: "bg-amber-100 text-amber-800 dark:bg-amber-950 dark:text-amber-200",
  QUALIFIED: "bg-violet-100 text-violet-800 dark:bg-violet-950 dark:text-violet-200",
  UNQUALIFIED: "bg-zinc-100 text-zinc-700 dark:bg-zinc-800 dark:text-zinc-300",
  CUSTOMER: "bg-emerald-100 text-emerald-800 dark:bg-emerald-950 dark:text-emerald-200",
};

export function LeadStatusBadge({ status }: { status: LeadStatus }) {
  return (
    <Badge variant="secondary" className={cn("border-transparent", STYLES[status])}>
      {leadStatusLabels[status]}
    </Badge>
  );
}
