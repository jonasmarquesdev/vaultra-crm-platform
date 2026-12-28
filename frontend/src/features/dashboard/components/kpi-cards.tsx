import {
  CalendarClockIcon,
  CircleDollarSignIcon,
  PercentIcon,
  TrophyIcon,
  UserRoundSearchIcon,
  type LucideIcon,
} from "lucide-react";

import { Card, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Progress } from "@/components/ui/progress";
import { formatCount, formatCurrency, formatNumber, formatPercent } from "@/lib/format";
import { cn } from "@/lib/utils";
import type { DashboardResponse } from "@/types/api";

type Kpi = {
  label: string;
  value: string;
  hint: string;
  icon: LucideIcon;
  /** Parte de um todo, de 0 a 1: desenha uma barra ao lado do valor. */
  progress?: number;
  tone?: "default" | "warning";
};

function buildKpis(data: DashboardResponse): Kpi[] {
  return [
    {
      label: "Leads",
      value: formatNumber(data.totalLeads),
      hint: `${formatCount(data.newLeadsLast30Days, "novo", "novos")} em 30 dias`,
      icon: UserRoundSearchIcon,
    },
    {
      label: "Valor em pipeline",
      value: formatCurrency(data.pipelineValue),
      hint: `${formatCount(data.openDeals, "oportunidade", "oportunidades")} em aberto`,
      icon: CircleDollarSignIcon,
    },
    {
      label: "Ganhos",
      value: formatCurrency(data.wonValue),
      hint: formatCount(data.wonDeals, "negócio fechado", "negócios fechados"),
      icon: TrophyIcon,
    },
    {
      label: "Taxa de conversão",
      value: formatPercent(data.conversionRate),
      hint: `${formatCount(data.wonDeals, "ganho", "ganhos")} × ${formatCount(data.lostDeals, "perdido", "perdidos")}`,
      icon: PercentIcon,
      progress: data.conversionRate,
    },
    {
      label: "Follow-ups hoje",
      value: formatNumber(data.followUpsToday),
      hint:
        data.followUpsOverdue > 0 ? formatCount(data.followUpsOverdue, "atrasado", "atrasados") : "Nenhum atrasado",
      icon: CalendarClockIcon,
      tone: data.followUpsOverdue > 0 ? "warning" : "default",
    },
  ];
}

/** Os dois cartões em reais são mais largos, para o valor caber inteiro. */
export const kpiGrid =
  "grid gap-4 sm:grid-cols-2 @3xl:grid-cols-3 @5xl:grid-cols-[minmax(0,3fr)_minmax(0,4fr)_minmax(0,4fr)_minmax(0,3fr)_minmax(0,3fr)]";

export function KpiCards({ data }: { data: DashboardResponse }) {
  return (
    <div className={kpiGrid}>
      {buildKpis(data).map((kpi) => (
        <Card key={kpi.label} className="gap-2">
          <CardHeader>
            <div className="flex items-center justify-between gap-2">
              <CardDescription>{kpi.label}</CardDescription>
              <kpi.icon className="size-4 text-muted-foreground" />
            </div>
            <div className="flex items-center gap-3">
              <CardTitle className="text-2xl tabular-nums">{kpi.value}</CardTitle>
              {kpi.progress !== undefined && (
                <Progress
                  aria-hidden
                  value={kpi.progress * 100}
                  className="flex-1 *:data-[slot=progress-indicator]:bg-chart-1"
                />
              )}
            </div>
            <p className={cn("text-xs text-muted-foreground", kpi.tone === "warning" && "text-warning")}>
              {kpi.hint}
            </p>
          </CardHeader>
        </Card>
      ))}
    </div>
  );
}
