"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useEffectEvent,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from "react";

import type { AppNotification, ConversationSummary, ConversationViewers, Message } from "@/types/api";

export type RealtimeStatus = "connecting" | "open" | "closed";

/** Eventos do stream e o conteúdo de cada um. */
export type RealtimeEvents = {
  "message.created": Message;
  "message.status": Message;
  "conversation.updated": ConversationSummary;
  /** Só chega a quem está com a conversa aberta. */
  "conversation.presence": ConversationViewers;
  "interaction.updated": { id: string; leadId: string };
  "follow-up.updated": { id: string; leadId: string | null };
  /** Lead cadastrado, alterado ou excluído. Só o id, porque chega também a quem não pode ver o lead. */
  "lead.updated": { id: string };
  /** Lead que nasceu sozinho, de uma mensagem de número novo. */
  "lead.received": { id: string; conversationId: string };
  /** Só chega a quem é o destinatário. */
  "notification.created": AppNotification;
  /** A própria pessoa marcou notificações como lidas, talvez em outra aba. */
  "notification.read": Record<string, never>;
};

export type RealtimeEventName = keyof RealtimeEvents;

type Subscription = {
  names: readonly RealtimeEventName[];
  onEvent: (payload: never) => void;
  onReconnect?: () => void;
};

type Realtime = {
  status: RealtimeStatus;
  subscribe: (subscription: Subscription) => () => void;
};

const STREAM_URL = "/api/backend/realtime/stream";
const EVENT_NAMES: readonly RealtimeEventName[] = [
  "message.created",
  "message.status",
  "conversation.updated",
  "conversation.presence",
  "interaction.updated",
  "follow-up.updated",
  "lead.updated",
  "lead.received",
  "notification.created",
  "notification.read",
];
/** O EventSource reconecta sozinho quando a conexão cai, mas desiste se a resposta for um erro HTTP. */
const REOPEN_DELAY_MS = 15_000;

const RealtimeContext = createContext<Realtime | null>(null);

function parse(data: string): unknown {
  try {
    return JSON.parse(data);
  } catch {
    return null;
  }
}

/**
 * Mantém uma única conexão SSE por aba (via BFF, mesmo domínio, cookies enviados automaticamente) e distribui os
 * eventos às telas. É uma só de propósito: em HTTP/1.1 o navegador abre no máximo 6 conexões por domínio, e cada
 * stream ocupa uma delas enquanto a aba estiver aberta.
 */
export function RealtimeProvider({ children }: { children: ReactNode }) {
  const [status, setStatus] = useState<RealtimeStatus>("connecting");
  const subscriptions = useRef(new Set<Subscription>());

  useEffect(() => {
    const current = subscriptions.current;
    let source: EventSource;
    let reopenTimer: ReturnType<typeof setTimeout> | undefined;
    let connectedBefore = false;

    const open = () => {
      setStatus("connecting");
      source = new EventSource(STREAM_URL);
      for (const name of EVENT_NAMES) {
        source.addEventListener(name, (event: MessageEvent<string>) => {
          const payload = parse(event.data);
          if (payload) {
            current.forEach((item) => item.names.includes(name) && item.onEvent(payload as never));
          }
        });
      }
      source.onopen = () => {
        setStatus("open");
        if (connectedBefore) {
          current.forEach((item) => item.onReconnect?.());
        }
        connectedBefore = true;
      };
      source.onerror = () => {
        if (source.readyState === EventSource.CLOSED) {
          setStatus("closed");
          reopenTimer = setTimeout(open, REOPEN_DELAY_MS);
        } else {
          setStatus("connecting");
        }
      };
    };

    const close = () => {
      clearTimeout(reopenTimer);
      source.close();
    };
    // Ao sair, o navegador guarda a página para o botão Voltar. Com a conexão aberta, bastam seis guardadas para não
    // sobrar nenhuma para as chamadas da página seguinte.
    const reopen = (event: PageTransitionEvent) => {
      if (event.persisted) {
        open();
      }
    };

    open();
    window.addEventListener("pagehide", close);
    window.addEventListener("pageshow", reopen);
    return () => {
      window.removeEventListener("pagehide", close);
      window.removeEventListener("pageshow", reopen);
      close();
    };
  }, []);

  const subscribe = useCallback((subscription: Subscription) => {
    const current = subscriptions.current;
    current.add(subscription);
    return () => {
      current.delete(subscription);
    };
  }, []);

  const value = useMemo(() => ({ status, subscribe }), [status, subscribe]);

  return <RealtimeContext.Provider value={value}>{children}</RealtimeContext.Provider>;
}

function useRealtime(): Realtime {
  const realtime = useContext(RealtimeContext);
  if (!realtime) {
    throw new Error("O tempo real precisa ser usado dentro do AppShell");
  }
  return realtime;
}

export function useRealtimeStatus(): RealtimeStatus {
  return useRealtime().status;
}

/**
 * Executa {@code onEvent} a cada evento recebido. O que aconteceu durante uma queda da conexão não é reenviado:
 * use {@code onReconnect} para recarregar os dados.
 *
 * @param names lista estável (constante fora do componente)
 */
export function useRealtimeEvent<K extends RealtimeEventName>(
  names: readonly K[],
  onEvent: (payload: RealtimeEvents[K]) => void,
  onReconnect?: () => void,
) {
  const { subscribe } = useRealtime();
  const handleEvent = useEffectEvent(onEvent);
  const handleReconnect = useEffectEvent(() => onReconnect?.());

  useEffect(
    () =>
      subscribe({
        names,
        onEvent: (payload: RealtimeEvents[K]) => handleEvent(payload),
        onReconnect: () => handleReconnect(),
      }),
    [subscribe, names],
  );
}

/**
 * Recarrega dados quando algum dos eventos chega (ou a conexão volta), agrupando rajadas, como várias mensagens
 * seguidas, num único recarregamento.
 *
 * @param names lista estável (constante fora do componente)
 */
export function useRealtimeRefresh(names: readonly RealtimeEventName[], refresh: () => void, debounceMs = 800) {
  const timer = useRef<ReturnType<typeof setTimeout>>(undefined);

  const schedule = () => {
    clearTimeout(timer.current);
    timer.current = setTimeout(refresh, debounceMs);
  };
  useRealtimeEvent(names, schedule, schedule);

  useEffect(() => () => clearTimeout(timer.current), []);
}
