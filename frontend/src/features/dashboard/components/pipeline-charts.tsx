"use client";

import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Label,
  Pie,
  PieChart,
  Text,
  XAxis,
  YAxis,
  type XAxisTickContentProps,
} from "recharts";

import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import {
  ChartContainer,
  ChartLegend,
  ChartLegendContent,
  ChartTooltip,
  ChartTooltipContent,
  type ChartConfig,
} from "@/components/ui/chart";
import { formatCompactCurrency, formatCount, formatCurrency, formatPercent } from "@/lib/format";
import type { DashboardResponse, StageType } from "@/types/api";

import { inPeriod } from "../period";

// Séries fixas da identidade: em aberto = chart-1, ganhos = chart-2 (ouro), perdidos = chart-3 (perda não é erro).
const STAGE_COLORS: Record<StageType, string> = {
  OPEN: "var(--chart-1)",
  WON: "var(--chart-2)",
  LOST: "var(--chart-3)",
};

const stagesConfig = {
  count: { label: "Oportunidades" },
  value: { label: "Valor" },
} satisfies ChartConfig;

const outcomeConfig = {
  won: { label: "Ganhos", color: STAGE_COLORS.WON },
  lost: { label: "Perdidos", color: STAGE_COLORS.LOST },
} satisfies ChartConfig;

/** Nome da etapa na largura da coluna dela: quebra a linha em vez de invadir o nome vizinho. */
function StageTick({ x, y, width, visibleTicksCount, payload }: XAxisTickContentProps) {
  return (
    <Text
      x={x}
      y={y}
      width={Number(width) / visibleTicksCount}
      textAnchor="middle"
      verticalAnchor="start"
      lineHeight="1.15em"
      style={{ fontSize: "11px" }}
    >
      {String(payload.value).replace("/", "/ ")}
    </Text>
  );
}

const stageAxis = { dataKey: "name", tickLine: false, axisLine: false, tickMargin: 8, interval: 0, height: 44 } as const;

export function StageCharts({ data }: { data: DashboardResponse }) {
  const period = data.days === null ? "" : ` Ganho e perdido contam o que fechou ${inPeriod(data.days)}.`;
  const stages = data.dealsByStage.map((stage) => ({
    name: stage.stageName,
    type: stage.type,
    count: stage.count,
    value: stage.value,
  }));

  return (
    <>
      <Card>
        <CardHeader>
          <CardTitle>Oportunidades por etapa</CardTitle>
          <CardDescription>Quantidade em cada etapa do funil.{period}</CardDescription>
        </CardHeader>
        <CardContent>
          <ChartContainer config={stagesConfig} className="aspect-auto h-72 w-full">
            <BarChart data={stages} margin={{ left: -16, right: 8 }}>
              <CartesianGrid vertical={false} />
              <XAxis {...stageAxis} tick={StageTick} />
              <YAxis allowDecimals={false} tickLine={false} axisLine={false} />
              <ChartTooltip
                cursor={false}
                content={
                  <ChartTooltipContent formatter={(value) => formatCount(Number(value), "oportunidade", "oportunidades")} />
                }
              />
              <Bar dataKey="count" radius={6}>
                {stages.map((stage) => (
                  <Cell key={stage.name} fill={STAGE_COLORS[stage.type]} />
                ))}
              </Bar>
            </BarChart>
          </ChartContainer>
        </CardContent>
      </Card>
      <Card>
        <CardHeader>
          <CardTitle>Valor por etapa</CardTitle>
          <CardDescription>Soma do valor das oportunidades.{period}</CardDescription>
        </CardHeader>
        <CardContent>
          <ChartContainer config={stagesConfig} className="aspect-auto h-72 w-full">
            <BarChart data={stages} margin={{ right: 8 }}>
              <CartesianGrid vertical={false} />
              <XAxis {...stageAxis} tick={StageTick} />
              <YAxis
                tickLine={false}
                axisLine={false}
                width={72}
                tickFormatter={(value: number) => formatCompactCurrency(value)}
              />
              <ChartTooltip
                cursor={false}
                content={<ChartTooltipContent formatter={(value) => formatCurrency(Number(value))} />}
              />
              <Bar dataKey="value" radius={6}>
                {stages.map((stage) => (
                  <Cell key={stage.name} fill={STAGE_COLORS[stage.type]} />
                ))}
              </Bar>
            </BarChart>
          </ChartContainer>
        </CardContent>
      </Card>
    </>
  );
}

export function OutcomeChart({ data, className }: { data: DashboardResponse; className?: string }) {
  const closed = data.wonDeals + data.lostDeals;
  const outcomes = [
    { key: "won", label: "Ganhos", count: data.wonDeals, fill: "var(--color-won)" },
    { key: "lost", label: "Perdidos", count: data.lostDeals, fill: "var(--color-lost)" },
  ];

  return (
    <Card className={className}>
      <CardHeader>
        <CardTitle>Resultado dos fechamentos</CardTitle>
        <CardDescription>Oportunidades ganhas × perdidas {inPeriod(data.days)}.</CardDescription>
      </CardHeader>
      <CardContent>
        {closed === 0 ? (
          <p className="flex h-60 items-center justify-center text-center text-sm text-muted-foreground">
            {data.days === null
              ? "Nenhuma oportunidade encerrada ainda."
              : `Nenhuma oportunidade encerrada ${inPeriod(data.days)}.`}
          </p>
        ) : (
          <ChartContainer config={outcomeConfig} className="mx-auto aspect-square h-60">
            <PieChart>
              <ChartTooltip cursor={false} content={<ChartTooltipContent nameKey="key" hideLabel />} />
              <Pie data={outcomes} dataKey="count" nameKey="key" innerRadius={60} strokeWidth={4}>
                <Label
                  content={({ viewBox }) => {
                    if (viewBox && "cx" in viewBox && "cy" in viewBox) {
                      return (
                        <text x={viewBox.cx} y={viewBox.cy} textAnchor="middle" dominantBaseline="middle">
                          <tspan x={viewBox.cx} y={viewBox.cy} className="fill-foreground text-2xl font-semibold">
                            {formatPercent(data.conversionRate)}
                          </tspan>
                          <tspan
                            x={viewBox.cx}
                            y={(viewBox.cy ?? 0) + 22}
                            className="fill-muted-foreground text-xs"
                          >
                            conversão
                          </tspan>
                        </text>
                      );
                    }
                    return null;
                  }}
                />
              </Pie>
              <ChartLegend content={<ChartLegendContent nameKey="key" />} />
            </PieChart>
          </ChartContainer>
        )}
      </CardContent>
    </Card>
  );
}
