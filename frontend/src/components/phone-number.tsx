"use client";

import { EyeIcon, EyeOffIcon } from "lucide-react";
import { useState } from "react";

import { Button } from "@/components/ui/button";
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip";
import { formatPhone, maskPhone } from "@/lib/format";
import { cn } from "@/lib/utils";

/** Telefone mascarado, para usar onde não cabe um botão, como dentro de outro botão ou de uma opção de lista. */
export function MaskedPhone({ value }: { value: string }) {
  return (
    <>
      <span aria-hidden>{maskPhone(value)}</span>
      <span className="sr-only">telefone com final {value.slice(-4)}</span>
    </>
  );
}

type PhoneNumberProps = { value: string | null | undefined; className?: string };

/**
 * Telefone mascarado com o botão que mostra o número completo. Fica à mostra até a pessoa esconder ou sair da tela; num
 * lugar que troca de contato sem desmontar, passe uma `key` por contato.
 */
export function PhoneNumber({ value, className }: PhoneNumberProps) {
  const [visible, setVisible] = useState(false);
  if (!value) {
    return <span className={className}>—</span>;
  }
  const action = visible ? "Esconder telefone" : "Mostrar telefone";
  return (
    <span className={cn("inline-flex items-center gap-1 whitespace-nowrap tabular-nums", className)}>
      {/* Largura reservada: o botão não sai do lugar ao mostrar o número. */}
      <span className="min-w-[12ch]">{visible ? formatPhone(value) : <MaskedPhone value={value} />}</span>
      <Tooltip>
        <TooltipTrigger asChild>
          <Button
            type="button"
            variant="ghost"
            size="icon-xs"
            className="-my-1 text-muted-foreground"
            aria-label={action}
            onClick={() => setVisible(!visible)}
          >
            {visible ? <EyeOffIcon /> : <EyeIcon />}
          </Button>
        </TooltipTrigger>
        <TooltipContent>{action}</TooltipContent>
      </Tooltip>
    </span>
  );
}
