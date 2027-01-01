/** Período dos leads novos e dos fechamentos, em dias. Nulo é todo o histórico. */
export type PeriodDays = number | null;

export const PERIODS: { days: PeriodDays; label: string }[] = [
  { days: 7, label: "7 dias" },
  { days: 30, label: "30 dias" },
  { days: 90, label: "90 dias" },
  { days: null, label: "Tudo" },
];

export const DEFAULT_PERIOD: PeriodDays = 30;

/** "nos últimos 30 dias" ou "em todo o período". */
export function inPeriod(days: PeriodDays): string {
  return days === null ? "em todo o período" : `nos últimos ${days} dias`;
}
