"use client";

import { RadioGroup } from "radix-ui";

import { cn } from "@/lib/utils";

import { PERIODS, type PeriodDays } from "../period";

type PeriodFilterProps = {
  value: PeriodDays;
  onValueChange: (days: PeriodDays) => void;
  className?: string;
};

/** Escolha de um período só, com a aparência das abas. */
export function PeriodFilter({ value, onValueChange, className }: PeriodFilterProps) {
  return (
    <RadioGroup.Root
      aria-label="Período"
      orientation="horizontal"
      value={String(value)}
      onValueChange={(next) => onValueChange(PERIODS.find(({ days }) => String(days) === next)?.days ?? null)}
      className={cn("inline-flex h-8 w-fit items-center rounded-lg bg-muted p-[3px]", className)}
    >
      {PERIODS.map(({ days, label }) => (
        <RadioGroup.Item
          key={label}
          value={String(days)}
          className="inline-flex h-full items-center rounded-md border border-transparent px-2.5 text-sm font-medium whitespace-nowrap text-muted-foreground transition-all outline-none hover:text-foreground focus-visible:border-ring focus-visible:ring-[3px] focus-visible:ring-ring/50 data-checked:bg-background data-checked:text-foreground data-checked:shadow-sm dark:data-checked:border-input dark:data-checked:bg-input/30"
        >
          {label}
        </RadioGroup.Item>
      ))}
    </RadioGroup.Root>
  );
}
