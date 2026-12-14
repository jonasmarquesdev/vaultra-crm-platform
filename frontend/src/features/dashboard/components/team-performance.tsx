import { Badge } from "@/components/ui/badge";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { formatCount, formatCurrency, formatNumber } from "@/lib/format";
import { roleLabels } from "@/lib/labels";
import type { TeamMemberMetric } from "@/types/api";

/** Desempenho por membro da equipe (visível apenas para o administrador). */
export function TeamPerformance({ team }: { team: TeamMemberMetric[] }) {
  return (
    <Card>
      <CardHeader>
        <CardTitle>Desempenho da equipe</CardTitle>
        <CardDescription>Carteira, resultados e follow-ups pendentes por pessoa.</CardDescription>
      </CardHeader>
      <CardContent>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Membro</TableHead>
              <TableHead className="text-right">Leads</TableHead>
              <TableHead className="text-right">Em aberto</TableHead>
              <TableHead className="text-right">Ganhos</TableHead>
              <TableHead className="text-right">Valor ganho</TableHead>
              <TableHead className="text-right">Follow-ups</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {team.map((member) => (
              <TableRow key={member.userId}>
                <TableCell>
                  <p className="font-medium">{member.name}</p>
                  <p className="text-xs text-muted-foreground">{roleLabels[member.role]}</p>
                </TableCell>
                <TableCell className="text-right tabular-nums">{formatNumber(member.leads)}</TableCell>
                <TableCell className="text-right tabular-nums">{formatNumber(member.openDeals)}</TableCell>
                <TableCell className="text-right tabular-nums">{formatNumber(member.wonDeals)}</TableCell>
                <TableCell className="text-right tabular-nums">{formatCurrency(member.wonValue)}</TableCell>
                <TableCell className="text-right">
                  <span className="inline-flex items-center gap-1.5 tabular-nums">
                    {formatNumber(member.pendingFollowUps)}
                    {member.overdueFollowUps > 0 && (
                      <Badge variant="warning">{formatCount(member.overdueFollowUps, "atrasado", "atrasados")}</Badge>
                    )}
                  </span>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </CardContent>
    </Card>
  );
}
