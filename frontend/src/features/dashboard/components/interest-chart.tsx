"use client";

import { Bar, BarChart, CartesianGrid, LabelList, XAxis, YAxis } from "recharts";

import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { ChartContainer, ChartTooltip, type ChartConfig } from "@/components/ui/chart";
import { formatCount, formatCurrency } from "@/lib/format";
import type { DashboardResponse } from "@/types/api";

const config = {
  leads: { label: "Leads", color: "var(--chart-1)" },
} satisfies ChartConfig;

type Row = { name: string; leads: number; wonDeals: number; wonValue: number };

const ROW_HEIGHT = 36;

/** Leads por interesse do catálogo (uma série só, sem legenda); o tooltip traz também as vendas ganhas. */
export function InterestChart({ data }: { data: DashboardResponse }) {
  const rows: Row[] = data.byInterest.map((metric) => ({
    name: metric.name === null ? "Sem interesse" : metric.active ? metric.name : `${metric.name} (desativado)`,
    leads: metric.leads,
    wonDeals: metric.wonDeals,
    wonValue: metric.wonValue,
  }));
  const hasData = rows.some((row) => row.leads > 0 || row.wonDeals > 0);

  return (
    <Card>
      <CardHeader>
        <CardTitle>Leads por interesse</CardTitle>
        <CardDescription>O que os leads procuram, com as vendas ganhas de cada interesse no tooltip.</CardDescription>
      </CardHeader>
      <CardContent>
        {!hasData ? (
          <p className="flex h-60 items-center justify-center text-sm text-muted-foreground">
            Nenhum lead com interesse informado ainda.
          </p>
        ) : (
          <ChartContainer
            config={config}
            className="aspect-auto w-full"
            style={{ height: Math.max(rows.length * ROW_HEIGHT + 24, 160) }}
          >
            <BarChart data={rows} layout="vertical" margin={{ left: 8, right: 40 }}>
              <CartesianGrid horizontal={false} />
              <XAxis type="number" allowDecimals={false} tickLine={false} axisLine={false} hide />
              <YAxis
                type="category"
                dataKey="name"
                tickLine={false}
                axisLine={false}
                width={170}
                fontSize={12}
                tickFormatter={(value: string) => (value.length > 26 ? `${value.slice(0, 25)}…` : value)}
              />
              <ChartTooltip cursor={false} content={<InterestTooltip />} />
              <Bar dataKey="leads" fill="var(--color-leads)" radius={4} barSize={18}>
                <LabelList dataKey="leads" position="right" className="fill-muted-foreground" fontSize={12} />
              </Bar>
            </BarChart>
          </ChartContainer>
        )}
      </CardContent>
    </Card>
  );
}

function InterestTooltip({ active, payload }: { active?: boolean; payload?: { payload: Row }[] }) {
  const row = active ? payload?.[0]?.payload : undefined;
  if (!row) {
    return null;
  }
  return (
    <div className="grid min-w-44 gap-1 rounded-lg border bg-background px-3 py-2 text-xs shadow-xl">
      <p className="font-medium">{row.name}</p>
      <p className="text-muted-foreground">{formatCount(row.leads, "lead", "leads")}</p>
      <p className="text-muted-foreground">
        {formatCount(row.wonDeals, "venda ganha", "vendas ganhas")} · {formatCurrency(row.wonValue)}
      </p>
    </div>
  );
}
