import { SelectTrigger, SelectValue } from "@/components/ui/select";
import { cn } from "@/lib/utils";

type FilterTriggerProps = { label: string; placeholder?: string; className?: string };

/** Gatilho de um Select usado como filtro, com o nome do campo à frente do valor: "Status: Todos". */
export function FilterTrigger({ label, placeholder, className }: FilterTriggerProps) {
  return (
    <SelectTrigger
      aria-label={`Filtrar por ${label.toLowerCase()}`}
      className={cn(
        "max-w-full *:data-[slot=select-value]:block *:data-[slot=select-value]:truncate sm:max-w-76",
        className,
      )}
    >
      <span className="text-muted-foreground">{label}:</span>
      <SelectValue placeholder={placeholder} />
    </SelectTrigger>
  );
}
