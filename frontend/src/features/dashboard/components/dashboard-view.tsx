"use client";

import { RefreshCwIcon } from "lucide-react";
import { useState } from "react";

import { PageHeader } from "@/components/page-header";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { useSession } from "@/features/auth/session-context";
import { InterestSelect } from "@/features/catalog/components/interest-select";
import { NO_INTEREST } from "@/features/catalog/constants";

import { useDashboard } from "../api";
import { InterestChart } from "./interest-chart";
import { KpiCards } from "./kpi-cards";
import { OutcomeChart, StageCharts } from "./pipeline-charts";
import { TeamPerformance } from "./team-performance";

export function DashboardView() {
  const { me, isAdmin } = useSession();
  const [interestFilter, setInterestFilter] = useState(NO_INTEREST);
  const { data, isPending, isFetching, refetch } = useDashboard(
    interestFilter === NO_INTEREST ? null : interestFilter,
  );
  const firstName = me.name.split(" ")[0];
  const scope = isAdmin ? "Visão geral comercial da empresa" : "Seus indicadores comerciais";

  return (
    <>
      <PageHeader
        title={`Olá, ${firstName}`}
        description={interestFilter === NO_INTEREST ? `${scope}.` : `${scope}, filtrados por interesse.`}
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
            <Button variant="outline" size="sm" onClick={() => void refetch()} disabled={isFetching}>
              <RefreshCwIcon className={isFetching ? "animate-spin" : undefined} />
              Atualizar
            </Button>
          </>
        }
      />
      {isPending || !data ? (
        <div className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-5">
            {Array.from({ length: 5 }, (_, index) => (
              <Skeleton key={index} className="h-28 rounded-xl" />
            ))}
          </div>
          <Skeleton className="h-80 rounded-xl" />
        </div>
      ) : (
        <div className="space-y-4">
          <KpiCards data={data} />
          <StageCharts data={data} />
          <div className="grid gap-4 xl:grid-cols-[minmax(0,1fr)_minmax(0,2fr)]">
            <OutcomeChart data={data} />
            <InterestChart data={data} />
          </div>
          {isAdmin && data.team.length > 0 && <TeamPerformance team={data.team} />}
        </div>
      )}
    </>
  );
}
