import { useEffect } from "react";

import { hardNavigate } from "@/lib/navigation";
import type { MeResponse } from "@/types/api";

const CHANNEL_NAME = "vaultra-session";

function sessionKey(me: MeResponse): string {
  return `${me.id}:${me.tenant.id}`;
}

/** Avisa as outras abas deste navegador de que a sessão mudou (login, cadastro ou troca de empresa). */
export function announceSession(me: MeResponse): void {
  const channel = new BroadcastChannel(CHANNEL_NAME);
  channel.postMessage(sessionKey(me));
  channel.close();
}

/**
 * Os cookies de sessão valem para o navegador todo. Se outra aba trocar de empresa, esta continuaria mostrando os dados
 * da anterior, mas salvaria na nova. Por isso ela recarrega assim que a troca acontece.
 */
export function useSessionSync(me: MeResponse): void {
  const current = sessionKey(me);

  useEffect(() => {
    const channel = new BroadcastChannel(CHANNEL_NAME);
    channel.onmessage = (event: MessageEvent<string>) => {
      if (event.data !== current) {
        hardNavigate("/dashboard");
      }
    };
    // Página devolvida pelo botão Voltar com o estado antigo em memória, talvez de outra empresa.
    const onPageShow = (event: PageTransitionEvent) => {
      if (event.persisted) {
        window.location.reload();
      }
    };
    window.addEventListener("pageshow", onPageShow);
    return () => {
      channel.close();
      window.removeEventListener("pageshow", onPageShow);
    };
  }, [current]);
}
