"use client";

import { RefreshCwIcon } from "lucide-react";
import { useState } from "react";

import { PageHeader } from "@/components/page-header";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip";
import { useSession } from "@/features/auth/session-context";
import { InterestSelect } from "@/features/catalog/components/interest-select";
import { NO_INTEREST } from "@/features/catalog/constants";
import { cn } from "@/lib/utils";

import { useDashboard } from "../api";
import { DEFAULT_PERIOD, inPeriod } from "../period";
import { InterestChart } from "./interest-chart";
import { KpiCards, kpiGrid } from "./kpi-cards";
import { PeriodFilter } from "./period-filter";
import { OutcomeChart, StageCharts } from "./pipeline-charts";
import { TeamPerformance } from "./team-performance";

export function DashboardView() {
  const { me, isAdmin } = useSession();
  const [interestFilter, setInterestFilter] = useState(NO_INTEREST);
  const [days, setDays] = useState(DEFAULT_PERIOD);
  const { data, isPending, isFetching, refetch } = useDashboard(
    days,
    interestFilter === NO_INTEREST ? null : interestFilter,
  );
  const firstName = me.name.split(" ")[0];
  const showTeam = isAdmin && !!data && data.team.length > 0;
  const scope = isAdmin ? `Resumo da ${me.tenant.name}` : "Seus indicadores";
  const filtered = interestFilter === NO_INTEREST ? "" : `, ${isAdmin ? "filtrado" : "filtrados"} por interesse`;

  return (
    <>
      <PageHeader
        title={`Olá, ${firstName}`}
        description={`${scope} ${inPeriod(days)}${filtered}`}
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
            <PeriodFilter value={days} onValueChange={setDays} />
            <Tooltip>
              <TooltipTrigger asChild>
                <Button
                  variant="outline"
                  size="icon"
                  aria-label="Atualizar"
                  onClick={() => void refetch()}
                  disabled={isFetching}
                >
                  <RefreshCwIcon className={isFetching ? "animate-spin" : undefined} />
                </Button>
              </TooltipTrigger>
              <TooltipContent>Atualizar</TooltipContent>
            </Tooltip>
          </>
        }
      />
      {isPending || !data ? (
        <div className="@container space-y-4">
          <div className={kpiGrid}>
            {Array.from({ length: 5 }, (_, index) => (
              <Skeleton key={index} className="h-28 rounded-xl" />
            ))}
          </div>
          <Skeleton className="h-80 rounded-xl" />
        </div>
      ) : (
        // As colunas seguem a largura do conteúdo, que muda quando a barra lateral abre ou recolhe.
        <div className="@container space-y-4">
          <KpiCards data={data} />
          <div className={cn("grid gap-4", showTeam && "@5xl:grid-cols-[minmax(0,1fr)_minmax(min-content,1fr)]")}>
            <InterestChart data={data} />
            {showTeam && <TeamPerformance team={data.team} />}
          </div>
          <div className="grid gap-4 @3xl:grid-cols-2 @5xl:grid-cols-[minmax(0,5fr)_minmax(0,5fr)_minmax(0,4fr)]">
            <StageCharts data={data} />
            <OutcomeChart data={data} className="@3xl:col-span-2 @5xl:col-span-1" />
          </div>
        </div>
      )}
    </>
  );
}
