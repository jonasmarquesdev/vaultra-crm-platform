import { TrophyIcon } from "lucide-react";
import type { ReactNode } from "react";

import { PersonAvatar } from "@/components/person-avatar";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Progress } from "@/components/ui/progress";
import { Table, TableBody, TableCell, TableFooter, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { formatCount, formatCurrency, formatNumber } from "@/lib/format";
import { roleLabels } from "@/lib/labels";
import type { DashboardResponse, TeamMemberMetric } from "@/types/api";

import { inPeriod } from "../period";

type Numbers = Pick<
  TeamMemberMetric,
  "leads" | "openDeals" | "wonDeals" | "wonValue" | "pendingFollowUps" | "overdueFollowUps"
>;

function sum(team: TeamMemberMetric[]): Numbers {
  const total = (key: keyof Numbers) => team.reduce((result, member) => result + member[key], 0);
  return {
    leads: total("leads"),
    openDeals: total("openDeals"),
    wonDeals: total("wonDeals"),
    wonValue: total("wonValue"),
    pendingFollowUps: total("pendingFollowUps"),
    overdueFollowUps: total("overdueFollowUps"),
  };
}

function NumberCells({ numbers, warnOverdue = false }: { numbers: Numbers; warnOverdue?: boolean }) {
  return (
    <>
      <NumberCell>{formatNumber(numbers.leads)}</NumberCell>
      <NumberCell>{formatNumber(numbers.openDeals)}</NumberCell>
      <NumberCell>{formatNumber(numbers.wonDeals)}</NumberCell>
      <NumberCell>{formatCurrency(numbers.wonValue)}</NumberCell>
      <NumberCell>
        <p>{formatNumber(numbers.pendingFollowUps)}</p>
        {warnOverdue && numbers.overdueFollowUps > 0 && (
          <p className="text-xs text-warning">{formatCount(numbers.overdueFollowUps, "atrasado", "atrasados")}</p>
        )}
      </NumberCell>
    </>
  );
}

function NumberCell({ children }: { children: ReactNode }) {
  return <TableCell className="text-right tabular-nums">{children}</TableCell>;
}

/** Resultado por pessoa, do maior valor ganho para o menor (visível apenas para o administrador). */
export function TeamPerformance({ data }: { data: DashboardResponse }) {
  const { days, team } = data;
  const best = Math.max(0, ...team.filter((member) => member.userId !== null).map((member) => member.wonValue));

  return (
    <Card>
      <CardHeader>
        <CardTitle>Desempenho da equipe</CardTitle>
        <CardDescription>
          {days === null ? "Resultados de todo o período por pessoa." : `Resultados dos últimos ${days} dias por pessoa.`}
        </CardDescription>
      </CardHeader>
      <CardContent>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Membro</TableHead>
              {/* Sem espaço, estes dois quebram a linha, e a largura fica para o gráfico ao lado. */}
              <TableHead className="text-right leading-tight whitespace-normal">{days === null ? "Leads" : "Leads novos"}</TableHead>
              <TableHead className="text-right leading-tight whitespace-normal">Em aberto</TableHead>
              <TableHead className="text-right">Ganhos</TableHead>
              <TableHead className="text-right">Valor ganho</TableHead>
              <TableHead className="text-right">Follow-ups</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {team.map((member) =>
              member.userId === null ? (
                <TableRow key="others">
                  <TableCell>
                    <p className="font-medium">Outros</p>
                    <p className="text-xs text-muted-foreground">Sem responsável ou fora da equipe</p>
                  </TableCell>
                  <NumberCells numbers={member} warnOverdue />
                </TableRow>
              ) : (
                // A barra ocupa a largura da linha, por baixo das colunas.
                <TableRow key={member.userId} className="relative *:pb-4">
                  <TableCell>
                    <div className="flex items-center gap-2.5">
                      <PersonAvatar name={member.name} seed={member.userId} />
                      <div className="min-w-0">
                        <div className="flex items-center gap-1.5">
                          <p className="truncate font-medium @5xl:max-w-40" title={member.name ?? undefined}>
                            {member.name}
                          </p>
                          {best > 0 && member.wonValue === best && (
                            <span title={`Maior valor ganho ${inPeriod(days)}`}>
                              <TrophyIcon aria-hidden className="size-4 text-warning" />
                              <span className="sr-only">Maior valor ganho</span>
                            </span>
                          )}
                        </div>
                        <p className="truncate text-xs text-muted-foreground @5xl:max-w-40">
                          {member.jobTitle ?? (member.role && roleLabels[member.role])}
                        </p>
                      </div>
                    </div>
                    <Progress
                      aria-hidden
                      value={best > 0 ? (member.wonValue / best) * 100 : 0}
                      className="absolute inset-x-2 bottom-1.5 w-auto *:data-[slot=progress-indicator]:bg-chart-1"
                    />
                  </TableCell>
                  <NumberCells numbers={member} warnOverdue />
                </TableRow>
              ),
            )}
          </TableBody>
          <TableFooter>
            <TableRow>
              <TableCell>Total</TableCell>
              <NumberCells numbers={sum(team)} />
            </TableRow>
          </TableFooter>
        </Table>
      </CardContent>
    </Card>
  );
}
