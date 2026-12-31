const DISPLAY_TIME_ZONE = "America/Sao_Paulo";

const currency = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
const compactCurrency = new Intl.NumberFormat("pt-BR", {
  style: "currency",
  currency: "BRL",
  notation: "compact",
  maximumFractionDigits: 1,
});
const integer = new Intl.NumberFormat("pt-BR");
const list = new Intl.ListFormat("pt-BR");
const percent = new Intl.NumberFormat("pt-BR", { style: "percent", maximumFractionDigits: 1 });
const date = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short", timeZone: DISPLAY_TIME_ZONE });
const dateTime = new Intl.DateTimeFormat("pt-BR", {
  dateStyle: "short",
  timeStyle: "short",
  timeZone: DISPLAY_TIME_ZONE,
});
const time = new Intl.DateTimeFormat("pt-BR", { timeStyle: "short", timeZone: DISPLAY_TIME_ZONE });
const relative = new Intl.RelativeTimeFormat("pt-BR", { numeric: "auto" });

export function formatCurrency(value: number | null | undefined): string {
  return currency.format(value ?? 0);
}

export function formatCompactCurrency(value: number | null | undefined): string {
  return compactCurrency.format(value ?? 0);
}

export function formatNumber(value: number | null | undefined): string {
  return integer.format(value ?? 0);
}

/** Quantidade com o substantivo concordando: "1 atrasado", "0 atrasados", "2 atrasados". */
export function formatCount(value: number | null | undefined, singular: string, plural: string): string {
  const count = value ?? 0;
  return `${integer.format(count)} ${count === 1 ? singular : plural}`;
}

/** "Ana", "Ana e Bruno", "Ana, Bruno e Caio". */
export function formatList(items: string[]): string {
  return list.format(items);
}

const moneyInput = new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 2 });

/** Valor monetário para edição em campo de texto: 250000.5 → "250.000,5". */
export function formatMoneyInput(value: number | null | undefined): string {
  return value === null || value === undefined ? "" : moneyInput.format(value);
}

/**
 * Lê um valor digitado em reais ("R$ 250.000,00", "250000", "1.500"). Com vírgula, os pontos são separadores
 * de milhar; sem vírgula, pontos em grupos de 3 dígitos também são milhar. Devolve {@code null} se vazio ou inválido.
 */
export function parseMoney(text: string): number | null {
  const cleaned = text.replace(/R\$|\s/g, "");
  if (!cleaned) {
    return null;
  }
  let normalized: string;
  if (cleaned.includes(",")) {
    normalized = cleaned.replace(/\./g, "").replace(",", ".");
  } else {
    // "1.500" e "2.000.000" são milhar; "1500.5" é decimal.
    normalized = /^\d{1,3}(\.\d{3})+$/.test(cleaned) ? cleaned.replace(/\./g, "") : cleaned;
  }
  if (!/^\d+(\.\d{1,2})?$/.test(normalized)) {
    return null;
  }
  const value = Number(normalized);
  return Number.isFinite(value) && value <= 999_999_999_999.99 ? value : null;
}

export function formatPercent(ratio: number | null | undefined): string {
  return percent.format(ratio ?? 0);
}

const wholePercent = new Intl.NumberFormat("pt-BR", { style: "percent", maximumFractionDigits: 0 });

/** Percentual sem casa decimal. Uma parte pequena não vira "0%", que diria que não há nada. */
export function formatWholePercent(ratio: number): string {
  return ratio > 0 && ratio < 0.005 ? "menos de 1%" : wholePercent.format(ratio);
}

/** Datas "puras" (yyyy-MM-dd) são exibidas sem conversão de fuso para não mudar o dia. */
export function formatDate(value: string | null | undefined): string {
  if (!value) {
    return "—";
  }
  if (/^\d{4}-\d{2}-\d{2}$/.test(value)) {
    const [year, month, day] = value.split("-");
    return `${day}/${month}/${year}`;
  }
  return date.format(new Date(value));
}

export function formatDateTime(value: string | null | undefined): string {
  return value ? dateTime.format(new Date(value)) : "—";
}

export function formatTime(value: string | null | undefined): string {
  return value ? time.format(new Date(value)) : "";
}

export function formatRelative(value: string | null | undefined): string {
  if (!value) {
    return "";
  }
  const diffSeconds = Math.round((new Date(value).getTime() - Date.now()) / 1000);
  const abs = Math.abs(diffSeconds);
  if (abs < 60) return relative.format(diffSeconds, "second");
  if (abs < 3600) return relative.format(Math.round(diffSeconds / 60), "minute");
  if (abs < 86_400) return relative.format(Math.round(diffSeconds / 3600), "hour");
  if (abs < 604_800) return relative.format(Math.round(diffSeconds / 86_400), "day");
  return formatDate(value);
}

const calendarDay = new Intl.DateTimeFormat("en-CA", {
  year: "numeric",
  month: "2-digit",
  day: "2-digit",
  timeZone: DISPLAY_TIME_ZONE,
});

/** Hoje, como data "pura" (yyyy-MM-dd). Num componente que fica aberto por horas, use o hook useToday. */
export function todayKey(): string {
  return calendarDay.format(new Date());
}

/** Dias de calendário entre o instante e {@link todayKey hoje}. */
function daysSince(value: string, today: string): number {
  return Math.round((Date.parse(today) - Date.parse(calendarDay.format(new Date(value)))) / 86_400_000);
}

/** Dias de calendário desde a data, sem hora: "hoje", "ontem", "há 12 dias". */
export function formatDaysAgo(value: string): string {
  const days = daysSince(value, todayKey());
  if (days <= 0) return "hoje";
  return days === 1 ? "ontem" : `há ${formatNumber(days)} dias`;
}

/** Há quanto tempo: "há 2 horas" nas últimas 24 horas e, antes disso, "ontem" ou "há 12 dias". */
export function formatElapsed(value: string): string {
  return Date.now() - Date.parse(value) < 86_400_000 ? formatRelative(value) : formatDaysAgo(value);
}

/** Se uma data "pura" (yyyy-MM-dd) já passou. A de hoje ainda não passou. */
export function isPastDay(value: string): boolean {
  return value < todayKey();
}

/** Dia de uma conversa: "Hoje", "Ontem" ou a data. */
export function formatDayLabel(value: string, today: string): string {
  const days = daysSince(value, today);
  if (days <= 0) return "Hoje";
  return days === 1 ? "Ontem" : formatDate(value);
}

const weekday = new Intl.DateTimeFormat("pt-BR", { weekday: "short", timeZone: DISPLAY_TIME_ZONE });

/** Última mensagem numa lista: "09:41" se foi hoje, "Ontem", "Seg" nos seis dias anteriores e a data antes disso. */
export function formatLastMessageTime(value: string | null, today: string): string {
  if (!value) return "";
  const days = daysSince(value, today);
  if (days <= 0) return formatTime(value);
  if (days === 1 || days >= 7) return formatDayLabel(value, today);
  const name = weekday.format(new Date(value)).replace(".", "");
  return name.charAt(0).toUpperCase() + name.slice(1);
}

/** Telefone guardado só com dígitos (E.164 sem "+"): "(19) 98888-4821" no Brasil, "+351912345678" fora dele. */
export function formatPhone(digits: string): string {
  const match = /^55(\d{2})(\d{4,5})(\d{4})$/.exec(digits);
  return match ? `(${match[1]}) ${match[2]}-${match[3]}` : `+${digits}`;
}

/** O mesmo telefone com o meio escondido, contra olhares de terceiros: "(19) 9••••-4821". */
export function maskPhone(digits: string): string {
  const match = /^55(\d{2})(9?)\d{4}(\d{4})$/.exec(digits);
  return match ? `(${match[1]}) ${match[2]}••••-${match[3]}` : `+•••• ${digits.slice(-4)}`;
}

/** Primeira e última inicial do nome, ignorando sinais: "Ana (Ipê) Souza" → "AS". */
export function initials(name: string | null | undefined): string {
  if (!name) {
    return "?";
  }
  const parts = name
    .split(/\s+/)
    .map((part) => /[\p{L}\p{N}]/u.exec(part)?.[0] ?? "")
    .filter(Boolean);
  const first = parts[0] ?? "";
  const last = parts.length > 1 ? parts[parts.length - 1] : "";
  return (first + last).toUpperCase() || "?";
}

/** Converte o valor de um input datetime-local (horário local do navegador) para ISO-8601 UTC. */
export function localDateTimeToIso(value: string): string {
  return new Date(value).toISOString();
}

/** Converte um instante ISO para o formato aceito por input datetime-local (horário local do navegador). */
export function isoToLocalDateTime(value: string | null | undefined): string {
  if (!value) {
    return "";
  }
  const d = new Date(value);
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}
