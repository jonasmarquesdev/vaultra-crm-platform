import { PersonAvatar } from "@/components/person-avatar";
import type { UserRef } from "@/types/api";

type PersonLabelProps = { person: UserRef | null; emptyLabel: string };

/** Avatar pequeno e nome, para células de tabela. Sem pessoa, mostra {@link PersonLabelProps.emptyLabel}. */
export function PersonLabel({ person, emptyLabel }: PersonLabelProps) {
  if (!person) {
    return <span className="text-muted-foreground">{emptyLabel}</span>;
  }
  return (
    <span className="flex items-center gap-2 whitespace-nowrap">
      <PersonAvatar name={person.name} seed={person.id} size="sm" />
      {person.name}
    </span>
  );
}
