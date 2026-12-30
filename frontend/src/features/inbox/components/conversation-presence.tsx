"use client";

import type { ReactNode } from "react";

import { PersonAvatar } from "@/components/person-avatar";
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip";
import { formatList } from "@/lib/format";
import { cn } from "@/lib/utils";
import type { ConversationViewer } from "@/types/api";

function Face({ tip, children }: { tip: string; children: ReactNode }) {
  return (
    <Tooltip>
      <TooltipTrigger asChild>
        <span className="relative">
          {children}
          <span className="absolute -right-0.5 -bottom-0.5 size-2 rounded-full bg-success ring-2 ring-card" />
        </span>
      </TooltipTrigger>
      <TooltipContent>{tip}</TooltipContent>
    </Tooltip>
  );
}

/** Ocupa até `max` posições; quando não cabem todos, a última conta os que faltam. */
function Faces({ people, max, className }: { people: ConversationViewer[]; max: number; className?: string }) {
  const shown = people.length > max ? people.slice(0, max - 1) : people;
  const hidden = people.slice(shown.length);
  return (
    <div aria-hidden className={cn("flex gap-0.5", className)}>
      {shown.map((person) => (
        <Face key={person.id} tip={`${person.name} está na conversa`}>
          <PersonAvatar name={person.name} seed={person.id} size="sm" />
        </Face>
      ))}
      {hidden.length > 0 && (
        <Face tip={`${formatList(hidden.map((person) => person.name))} estão na conversa`}>
          <span className="flex size-6 items-center justify-center rounded-full bg-muted text-xs text-muted-foreground">
            {shown.length > 0 && "+"}
            {hidden.length}
          </span>
        </Face>
      )}
    </div>
  );
}

/** Colegas com a mesma conversa aberta. Quanto mais largo o painel (o `@container`), mais avatares. */
export function ConversationPresence({ colleagues, compact }: { colleagues: ConversationViewer[]; compact: boolean }) {
  if (colleagues.length === 0) {
    return null;
  }
  return (
    <div className="flex shrink-0 items-center gap-2">
      <span className="sr-only">Na conversa: {formatList(colleagues.map((person) => person.name))}</span>
      <span
        aria-hidden
        className={cn("hidden text-sm text-muted-foreground", compact ? "@4xl:inline" : "@3xl:inline")}
      >
        Na conversa
      </span>
      <Faces people={colleagues} max={1} className="@3xs:hidden" />
      <Faces people={colleagues} max={2} className="hidden @3xs:flex @3xl:hidden" />
      <Faces people={colleagues} max={3} className="hidden @3xl:flex" />
    </div>
  );
}

/** Fica no fim do histórico, do lado das mensagens da equipe, onde a resposta vai aparecer. */
export function TypingIndicator({ colleagues }: { colleagues: ConversationViewer[] }) {
  if (colleagues.length === 0) {
    return null;
  }
  return (
    <div className="flex flex-col items-end gap-1">
      <span className="pt-1 text-right text-xs font-medium text-muted-foreground">
        {formatList(colleagues.map((person) => person.name))} {colleagues.length > 1 ? "estão" : "está"} digitando
      </span>
      <div aria-hidden className="flex items-center gap-1 rounded-2xl rounded-br-sm bg-accent px-3 py-3">
        {["", "[animation-delay:200ms]", "[animation-delay:400ms]"].map((delay) => (
          <span key={delay} className={cn("size-1.5 rounded-full bg-accent-foreground motion-safe:animate-pulse", delay)} />
        ))}
      </div>
    </div>
  );
}
