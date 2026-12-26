import { useSyncExternalStore } from "react";

import { todayKey } from "@/lib/format";

function subscribe(onChange: () => void) {
  const timer = setInterval(onChange, 60_000);
  return () => clearInterval(timer);
}

/** No servidor não há dia: a página é pré-renderizada, e o navegador preenche ao assumir. */
const serverSnapshot = () => "";

/** Dia de hoje (yyyy-MM-dd). Redesenha o componente só quando o dia vira, para "Hoje" não ficar velho na tela. */
export function useToday(): string {
  return useSyncExternalStore(subscribe, todayKey, serverSnapshot);
}
