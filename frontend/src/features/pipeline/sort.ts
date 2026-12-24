import type { Deal } from "@/types/api";

/** Ordem dos cards dentro de uma coluna do funil. */
export type DealSort = "RECENT" | "VALUE";

const byMostRecent = (a: Deal, b: Deal) => Date.parse(b.updatedAt) - Date.parse(a.updatedAt);

/** No maior valor, os empatados ficam do mais recente para o mais antigo. */
export function sortDeals(deals: Deal[], sort: DealSort): Deal[] {
  return [...deals].sort((a, b) => (sort === "VALUE" ? b.value - a.value : 0) || byMostRecent(a, b));
}
