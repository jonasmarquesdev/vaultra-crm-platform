// Assinatura antiga (símbolo ao lado do wordmark "vaultra" completo), guardada só como referência.
// A assinatura atual, em que o símbolo é o "v" do nome, está em vaultra-logo.tsx.
import type { SVGProps } from "react";

import { cn } from "@/lib/utils";

// Cores fixas da marca: o logo é arte, não segue o tema.
const COFRE_900 = "#0B3B31";
const OURO_500 = "#E3A72F";
const PAPEL = "#F7F6F2";

type Tone = "positive" | "negative";

type SymbolProps = SVGProps<SVGSVGElement> & {
  /** `container`: quadrado cofre-900 (ícone do app); `bare`: sem container, para fundos de marca. */
  variant?: "container" | "bare";
};

/** Símbolo Vaultra: o V do funil com a gota de ouro (o negócio fechado). */
export function VaultraSymbolAntigo({ variant = "container", className, ...props }: SymbolProps) {
  return (
    <svg viewBox="0 0 48 48" aria-hidden="true" focusable="false" className={cn("shrink-0", className)} {...props}>
      {variant === "container" && <rect width="48" height="48" rx="12" fill={COFRE_900} />}
      <path
        d="M12 11 20.1 27.4M36 11 27.9 27.4"
        fill="none"
        stroke={PAPEL}
        strokeWidth="7.25"
        strokeLinecap="round"
      />
      <circle cx="24" cy="36.6" r="4.4" fill={OURO_500} />
    </svg>
  );
}

type WordmarkProps = SVGProps<SVGSVGElement> & {
  /** `positive`: traço cofre-900 sobre fundos claros; `negative`: traço papel sobre fundos de marca. */
  tone?: Tone;
};

function WordmarkPaths({ tone }: { tone: Tone }) {
  return (
    <g
      fill="none"
      stroke={tone === "positive" ? COFRE_900 : PAPEL}
      strokeWidth="4.5"
      strokeLinecap="round"
      strokeLinejoin="round"
    >
      <path d="M2 16 10 36 18 16" />
      <circle cx="37" cy="26" r="10" />
      <path d="M47 16v20" />
      <path d="M56 16v10a10 10 0 0 0 20 0" />
      <path d="M76 16v20" />
      <path d="M85 6v30" />
      <path d="M99 8v28M94 16h10" />
      <path d="M113 16v20M113 26a10 10 0 0 1 10-10h2" />
      <circle cx="144" cy="26" r="10" />
      <path d="M154 16v20" />
    </g>
  );
}

/** Wordmark "vaultra" sozinho, recortado nos traços (para ficar ao lado de um símbolo já presente). */
export function VaultraWordmarkAntigo({ tone = "positive", className, ...props }: WordmarkProps) {
  return (
    <svg viewBox="-0.5 3.5 157 35" aria-hidden="true" focusable="false" className={cn("shrink-0", className)} {...props}>
      <WordmarkPaths tone={tone} />
    </svg>
  );
}

/**
 * Assinatura completa (símbolo + wordmark), idêntica a `vaultra-logo-antigo.svg` / `vaultra-logo-negativo-antigo.svg`:
 * positiva com container sobre fundos claros; negativa sem container sobre `brand` e `sidebar`.
 */
export function VaultraLogoAntigo({ tone = "positive", className, ...props }: WordmarkProps) {
  return (
    <svg viewBox="0 0 217 48" role="img" aria-label="Vaultra" className={cn("h-9 w-auto shrink-0", className)} {...props}>
      {tone === "positive" && <rect width="48" height="48" rx="12" fill={COFRE_900} />}
      <path
        d="M12 11 20.1 27.4M36 11 27.9 27.4"
        fill="none"
        stroke={PAPEL}
        strokeWidth="7.25"
        strokeLinecap="round"
      />
      <circle cx="24" cy="36.6" r="4.4" fill={OURO_500} />
      <g transform="translate(60 -2)">
        <WordmarkPaths tone={tone} />
      </g>
    </svg>
  );
}
