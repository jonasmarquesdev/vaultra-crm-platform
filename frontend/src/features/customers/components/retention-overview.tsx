"use client";

import { AlarmClockIcon, CalendarClockIcon, HeartHandshakeIcon, UserRoundXIcon, type LucideIcon } from "lucide-react";
import Link from "next/link";
import type { ReactNode } from "react";

import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { formatCount, formatDateTime, formatNumber, formatWholePercent } from "@/lib/format";
import { followUpKindLabels } from "@/lib/labels";
import { cn } from "@/lib/utils";
import type { LeadRef, RetentionSummary } from "@/types/api";

type KpiProps = {
  label: string;
  value: number;
  hint: ReactNode;
  icon: LucideIcon;
  warning?: boolean;
};

function Kpi({ label, value, hint, icon: Icon, warning = false }: KpiProps) {
  return (
    <Card className="gap-2">
      <CardHeader>
        <div className="flex items-center justify-between gap-2">
          <CardDescription>{label}</CardDescription>
          <Icon className="size-4 text-muted-foreground" />
        </div>
        <CardTitle className="text-2xl tabular-nums">{formatNumber(value)}</CardTitle>
        <div className={cn("text-xs text-muted-foreground", warning && "text-warning")}>{hint}</div>
      </CardHeader>
    </Card>
  );
}

type RetentionOverviewProps = {
  summary: RetentionSummary | undefined;
  isAdmin: boolean;
  onOpenCustomer: (customer: LeadRef) => void;
  /** Aplica o filtro de clientes sem contato na listagem. */
  onShowWithoutContact: () => void;
};

/** Indicadores de retenção (clientes sem contato, tarefas atrasadas e a vencer) e os próximos prazos. */
export function RetentionOverview({ summary, isAdmin, onOpenCustomer, onShowWithoutContact }: RetentionOverviewProps) {
  if (!summary) {
    return (
      <div className="grid gap-4 lg:grid-cols-2">
        <Skeleton className="h-60 w-full rounded-xl" />
        <Skeleton className="h-60 w-full rounded-xl" />
      </div>
    );
  }

  const share = summary.totalCustomers > 0 ? summary.withoutContact / summary.totalCustomers : 0;

  return (
    <div className="grid gap-4 lg:grid-cols-2">
      <div className="grid grid-cols-2 gap-4">
        <Kpi
          label="Clientes"
          value={summary.totalCustomers}
          hint="Com negócio ganho ou status Cliente"
          icon={HeartHandshakeIcon}
        />
        <Kpi
          label={`Sem contato há +${summary.inactiveDays} dias`}
          value={summary.withoutContact}
          warning={summary.withoutContact > 0}
          icon={UserRoundXIcon}
          hint={
            summary.withoutContact > 0 ? (
              <Button
                variant="link"
                className="h-auto p-0 text-xs text-warning"
                onClick={onShowWithoutContact}
              >
                {formatWholePercent(share)} da base · ver clientes
              </Button>
            ) : (
              "Todos com contato recente"
            )
          }
        />
        <Kpi
          label="Tarefas atrasadas"
          value={summary.overdueTasks}
          warning={summary.overdueTasks > 0}
          icon={AlarmClockIcon}
          hint={summary.overdueTasks > 0 ? "Revisões e contatos vencidos" : "Nenhuma atrasada"}
        />
        <Kpi
          label={`Vencem em ${summary.dueSoonDays} dias`}
          value={summary.dueSoonTasks}
          icon={CalendarClockIcon}
          hint="Tarefas pendentes de clientes"
        />
      </div>

      <Card className="gap-3">
        <CardHeader>
          <CardTitle>Próximos prazos</CardTitle>
          <CardDescription>
            Tarefas de clientes atrasadas ou que vencem nos próximos {summary.dueSoonDays} dias.
          </CardDescription>
        </CardHeader>
        <CardContent>
          {summary.upcoming.length === 0 ? (
            <p className="py-6 text-center text-sm text-muted-foreground">
              Nada para os próximos {summary.dueSoonDays} dias. Agende revisões periódicas no painel de cada cliente.
            </p>
          ) : (
            <ul className="-mx-2 max-h-44 space-y-0.5 overflow-y-auto">
              {summary.upcoming.map((task) => (
                <li key={task.id}>
                  <button
                    type="button"
                    className="flex w-full items-start justify-between gap-3 rounded-md px-2 py-1.5 text-left hover:bg-muted focus-visible:bg-muted focus-visible:outline-none"
                    onClick={() => onOpenCustomer(task.lead)}
                  >
                    <span className="min-w-0">
                      <span className="block truncate text-sm font-medium">{task.title}</span>
                      <span className="block truncate text-xs text-muted-foreground">
                        {task.lead.name}
                        {task.kind !== "FOLLOW_UP" && ` · ${followUpKindLabels[task.kind]}`}
                        {isAdmin && ` · ${task.assignee.name}`}
                      </span>
                    </span>
                    <span className="flex shrink-0 flex-col items-end gap-1">
                      <span className={cn("text-xs whitespace-nowrap", task.overdue && "font-medium text-warning")}>
                        {formatDateTime(task.dueAt)}
                      </span>
                      {task.overdue && <Badge variant="warning">Atrasada</Badge>}
                    </span>
                  </button>
                </li>
              ))}
            </ul>
          )}
          {summary.upcoming.length > 0 && summary.overdueTasks + summary.dueSoonTasks > summary.upcoming.length && (
            <p className="mt-2 text-xs text-muted-foreground">
              Mostrando as {formatCount(summary.upcoming.length, "primeira", "primeiras")}. Veja todas em{" "}
              <Link href="/follow-ups" className="underline underline-offset-4">
                Follow-ups
              </Link>
              .
            </p>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
