import { TrophyIcon } from "lucide-react";
import { toast } from "sonner";

import { formatCurrency } from "@/lib/format";
import type { Deal } from "@/types/api";

/** Aviso para quem ganhou o negócio. Os administradores são avisados pelo sino. */
export function showDealWon({ title, lead, value }: Deal) {
  toast(`Negócio ganho: ${title}`, {
    description: `${lead.name} · ${formatCurrency(value)}`,
    icon: <TrophyIcon className="size-4 text-warning" />,
  });
}
