import { UserIcon } from "lucide-react";
import type { ComponentProps } from "react";

import { Avatar, AvatarFallback } from "@/components/ui/avatar";
import { initials } from "@/lib/format";
import { cn } from "@/lib/utils";

/**
 * Tons de identificação. Vermelho fica de fora porque destructive é reservado para erro.
 * Todos passam de 4.5:1 entre texto e fundo, no claro e no escuro.
 */
const TONES = [
  "bg-info-soft text-info",
  "bg-warning-soft text-warning",
  "bg-success-soft text-success",
  "bg-avatar-violet-soft text-avatar-violet",
  "bg-muted text-muted-foreground",
] as const;

/** FNV-1a de 32 bits: a mesma semente dá sempre o mesmo tom, em qualquer tela e sessão. */
function hash(value: string): number {
  let h = 0x811c9dc5;
  for (let i = 0; i < value.length; i++) {
    h ^= value.charCodeAt(i);
    h = Math.imul(h, 0x01000193);
  }
  return h >>> 0;
}

type PersonAvatarProps = Omit<ComponentProps<typeof Avatar>, "children"> & {
  /** Nome exibido nas iniciais. Sem nome, mostra um ícone de pessoa; sem nome nem {@link seed}, em tom neutro. */
  name: string | null | undefined;
  /** Identificador estável da pessoa (id do lead, do usuário). Sem ele, a cor sai do nome. */
  seed?: string | null;
  /** Classes do miolo, para trocar a cor em fundos próprios como a barra lateral. */
  fallbackClassName?: string;
};

/** Avatar de pessoa com iniciais e cor estável. Decorativo por padrão: o nome já aparece ao lado. */
export function PersonAvatar({ name, seed, fallbackClassName, className, ...props }: PersonAvatarProps) {
  const key = seed || name;
  const tone = key ? TONES[hash(key) % TONES.length] : "bg-muted text-muted-foreground";
  const label = props["aria-label"];
  return (
    <Avatar aria-hidden={label ? undefined : true} role={label ? "img" : undefined} className={className} {...props}>
      <AvatarFallback className={cn("font-medium", tone, fallbackClassName)}>
        {name?.trim() ? initials(name) : <UserIcon className="size-[55%]" />}
      </AvatarFallback>
    </Avatar>
  );
}
