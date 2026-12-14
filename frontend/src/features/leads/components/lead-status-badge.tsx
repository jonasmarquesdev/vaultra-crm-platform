import { Badge } from "@/components/ui/badge";
import { leadStatusLabels } from "@/lib/labels";
import type { LeadStatus } from "@/types/api";

// Mapa de status da identidade Vaultra: só "Cliente" é sólido (é o objetivo).
const VARIANT: Record<LeadStatus, "info" | "warning" | "success" | "muted" | "default"> = {
  NEW: "info",
  CONTACTED: "warning",
  QUALIFIED: "success",
  UNQUALIFIED: "muted",
  CUSTOMER: "default",
};

export function LeadStatusBadge({ status }: { status: LeadStatus }) {
  return (
    <Badge variant={VARIANT[status]}>
      {leadStatusLabels[status]}
    </Badge>
  );
}
