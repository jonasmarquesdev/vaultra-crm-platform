"use client";

import { Bar, BarChart, Rectangle, XAxis, YAxis, type BarShapeProps } from "recharts";

import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { ChartContainer, ChartTooltip, type ChartConfig } from "@/components/ui/chart";
import { useIsMobile } from "@/hooks/use-mobile";
import { formatCount, formatCurrency, formatNumber } from "@/lib/format";
import type { DashboardResponse } from "@/types/api";

import { inPeriod } from "../period";

const config = {
  leads: { label: "Leads", color: "var(--chart-1)" },
} satisfies ChartConfig;

type Row = { name: string; leads: number; wonDeals: number; wonValue: number };

const ROW_HEIGHT = 36;
/** Espaço depois da maior barra, para o "248 · 20 ganhas". */
const LABEL_WIDTH = 112;
/** Em "style" e com "px": é assim que o recharts mede o texto para quebrar a linha. */
const TICK = { style: { fontSize: "12px" }, lineHeight: "1.15em" };

/** Leads por interesse do catálogo (uma série só, sem legenda); o tooltip traz também o valor ganho. */
export function InterestChart({ data }: { data: DashboardResponse }) {
  const isMobile = useIsMobile();
  const maxName = isMobile ? 26 : 50;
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
        <CardDescription>
          {data.days === null
            ? "O que os leads procuram, com as vendas ganhas de cada interesse."
            : `Leads novos e vendas ganhas ${inPeriod(data.days)}.`}
        </CardDescription>
      </CardHeader>
      <CardContent>
        {!hasData ? (
          <p className="flex h-60 items-center justify-center text-center text-sm text-muted-foreground">
            {data.days === null
              ? "Nenhum lead com interesse informado ainda."
              : `Nenhum lead novo e nenhuma venda ganha ${inPeriod(data.days)}.`}
          </p>
        ) : (
          <ChartContainer
            config={config}
            className="aspect-auto w-full"
            style={{ height: Math.max(rows.length * ROW_HEIGHT + 24, 160) }}
          >
            <BarChart data={rows} layout="vertical" margin={{ right: LABEL_WIDTH }}>
              <XAxis type="number" domain={[0, (max: number) => Math.max(max, 1)]} hide />
              <YAxis
                type="category"
                dataKey="name"
                tickLine={false}
                axisLine={false}
                width={isMobile ? 104 : 170}
                tick={TICK}
                tickFormatter={(value: string) => (value.length > maxName ? `${value.slice(0, maxName - 1)}…` : value)}
              />
              <ChartTooltip cursor={false} content={<InterestTooltip />} />
              <Bar dataKey="leads" fill="var(--color-leads)" barSize={18} shape={InterestBar} />
            </BarChart>
          </ChartContainer>
        )}
      </CardContent>
    </Card>
  );
}

/** Barra com "52 · 5 ganhas" no fim. Não usa LabelList porque ele pula as barras zeradas e desloca os rótulos. */
function InterestBar({ x, y, width, height, fill, payload }: BarShapeProps) {
  const row = payload as Row;
  return (
    <>
      <Rectangle x={x} y={y} width={width} height={height} fill={fill} radius={[0, 4, 4, 0]} />
      <text
        x={x + width + 8}
        y={y + height / 2}
        dominantBaseline="central"
        className="fill-muted-foreground tabular-nums"
      >
        <tspan className="fill-foreground text-sm font-medium">{formatNumber(row.leads)}</tspan>
        <tspan dx={6}>· {formatCount(row.wonDeals, "ganha", "ganhas")}</tspan>
      </text>
    </>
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
