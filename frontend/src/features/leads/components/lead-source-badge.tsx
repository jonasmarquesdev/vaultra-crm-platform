import {
  CalendarDaysIcon,
  GlobeIcon,
  MessageCircleIcon,
  Share2Icon,
  TagIcon,
  UsersIcon,
  type LucideIcon,
} from "lucide-react";

import { Badge } from "@/components/ui/badge";
import { leadSourceLabels } from "@/lib/labels";
import type { LeadSource } from "@/types/api";

const ICONS: Record<LeadSource, LucideIcon> = {
  WHATSAPP: MessageCircleIcon,
  WEBSITE: GlobeIcon,
  REFERRAL: UsersIcon,
  SOCIAL_MEDIA: Share2Icon,
  EVENT: CalendarDaysIcon,
  OTHER: TagIcon,
};

/** Origem do lead. Neutra de propósito: na lista, as cores são do status. */
export function LeadSourceBadge({ source }: { source: LeadSource }) {
  const Icon = ICONS[source];
  return (
    <Badge variant="outline" className="bg-muted/50 align-middle">
      <Icon className="text-muted-foreground" />
      {leadSourceLabels[source]}
    </Badge>
  );
}
