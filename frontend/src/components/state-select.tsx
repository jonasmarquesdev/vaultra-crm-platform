import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { UF_NAMES, UFS } from "@/lib/location";
import { NO_STATE } from "@/lib/location-schema";

type StateSelectProps = { id: string; value: string; onValueChange: (value: string) => void; invalid?: boolean };

/** Select das unidades federativas, com a opção de não informar ({@link NO_STATE}). */
export function StateSelect({ id, value, onValueChange, invalid }: StateSelectProps) {
  return (
    <Select value={value} onValueChange={onValueChange}>
      <SelectTrigger id={id} className="w-full" aria-invalid={invalid}>
        <SelectValue />
      </SelectTrigger>
      <SelectContent>
        <SelectItem value={NO_STATE}>Não informado</SelectItem>
        {UFS.map((uf) => (
          <SelectItem key={uf} value={uf}>
            {UF_NAMES[uf]}
          </SelectItem>
        ))}
      </SelectContent>
    </Select>
  );
}
