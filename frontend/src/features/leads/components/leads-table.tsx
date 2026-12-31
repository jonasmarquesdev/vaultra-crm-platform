"use client";

import {
  createColumnHelper,
  rowPaginationFeature,
  rowSortingFeature,
  tableFeatures,
  useTable,
  type OnChangeFn,
  type PaginationState,
  type SortingState,
} from "@tanstack/react-table";
import {
  ArrowDownIcon,
  ArrowUpDownIcon,
  ArrowUpIcon,
  MessageCircleIcon,
  MoreHorizontalIcon,
  PencilIcon,
  Trash2Icon,
} from "lucide-react";

import { PersonAvatar } from "@/components/person-avatar";
import { PersonLabel } from "@/components/person-label";
import { MaskedPhone } from "@/components/phone-number";
import { Button } from "@/components/ui/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { formatCount, formatDate, formatDateTime, formatElapsed } from "@/lib/format";
import { formatCity } from "@/lib/location";
import { cn } from "@/lib/utils";
import type { Lead } from "@/types/api";

import { LeadSourceBadge } from "./lead-source-badge";
import { LeadStatusBadge } from "./lead-status-badge";

const features = tableFeatures({ rowSortingFeature, rowPaginationFeature });
const helper = createColumnHelper<typeof features, Lead>();
const emptyRows: Lead[] = [];

export type LeadRowActions = {
  onEdit: (lead: Lead) => void;
  onDelete: (lead: Lead) => void;
  onOpenConversation: (lead: Lead) => void;
};

/** O que ajuda a reconhecer a pessoa. Sem profissão nem cidade, como em quem chega pelo WhatsApp, o contato dela. */
function LeadDetails({ lead }: { lead: Lead }) {
  const profile = [lead.occupation, formatCity(lead.city, lead.state)].filter(Boolean).join(" · ");
  const details = profile || (lead.phone ? <MaskedPhone value={lead.phone} /> : lead.email);
  return (
    details && (
      <p className="truncate text-xs text-muted-foreground" title={profile || undefined}>
        {details}
      </p>
    )
  );
}

/** Colunas ordenáveis no servidor (campos da resposta da API). */
const columns = helper.columns([
  helper.accessor("name", {
    header: "Nome",
    cell: ({ row }) => (
      <div className="flex items-center gap-3">
        <PersonAvatar className="size-9" name={row.original.name} seed={row.original.id} />
        <div className="max-w-50 min-w-0">
          <p className="truncate font-medium" title={row.original.name}>
            {row.original.name}
          </p>
          <LeadDetails lead={row.original} />
        </div>
      </div>
    ),
  }),
  helper.accessor("source", {
    header: "Origem",
    cell: (info) => <LeadSourceBadge source={info.getValue()} />,
  }),
  helper.accessor((lead) => lead.interest, {
    id: "interest",
    header: "Interesse",
    enableSorting: false,
    cell: (info) => {
      const interest = info.getValue();
      return interest ? (
        <span className={cn("block max-w-44 min-w-28 whitespace-normal", !interest.active && "text-muted-foreground")}>
          {interest.name}
        </span>
      ) : (
        <span className="text-muted-foreground">—</span>
      );
    },
  }),
  helper.accessor("owner", {
    header: "Responsável",
    enableSorting: false,
    cell: (info) => <PersonLabel person={info.getValue()} emptyLabel="Sem responsável" />,
  }),
  helper.accessor("status", {
    header: "Status",
    cell: (info) => <LeadStatusBadge status={info.getValue()} />,
  }),
  helper.accessor("lastContactAt", {
    header: "Último contato",
    cell: (info) => {
      const lastContactAt = info.getValue();
      return lastContactAt ? (
        <span title={formatDateTime(lastContactAt)}>{formatElapsed(lastContactAt)}</span>
      ) : (
        <span className="text-muted-foreground">Nenhum contato</span>
      );
    },
  }),
  helper.accessor("createdAt", {
    header: "Criado em",
    cell: (info) => formatDate(info.getValue()),
  }),
  helper.display({
    id: "actions",
    header: () => <span className="sr-only">Ações</span>,
    cell: ({ row, table }) => {
      const actions = (table.options.meta as { actions?: LeadRowActions } | undefined)?.actions;
      if (!actions) {
        return null;
      }
      const lead = row.original;
      return (
        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <Button variant="ghost" size="icon-sm" aria-label={`Ações do lead ${lead.name}`}>
              <MoreHorizontalIcon />
            </Button>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end">
            <DropdownMenuItem onSelect={() => actions.onEdit(lead)}>
              <PencilIcon />
              Editar
            </DropdownMenuItem>
            <DropdownMenuItem disabled={!lead.phone} onSelect={() => actions.onOpenConversation(lead)}>
              <MessageCircleIcon />
              Abrir conversa
            </DropdownMenuItem>
            <DropdownMenuSeparator />
            <DropdownMenuItem variant="destructive" onSelect={() => actions.onDelete(lead)}>
              <Trash2Icon />
              Excluir
            </DropdownMenuItem>
          </DropdownMenuContent>
        </DropdownMenu>
      );
    },
  }),
]);

type LeadsTableProps = {
  data: Lead[] | undefined;
  totalElements: number;
  loading: boolean;
  pagination: PaginationState;
  onPaginationChange: OnChangeFn<PaginationState>;
  sorting: SortingState;
  onSortingChange: OnChangeFn<SortingState>;
  actions: LeadRowActions;
};

/** Listagem com paginação e ordenação feitas no backend (modo manual do TanStack Table). */
export function LeadsTable({
  data,
  totalElements,
  loading,
  pagination,
  onPaginationChange,
  sorting,
  onSortingChange,
  actions,
}: LeadsTableProps) {
  const table = useTable({
    features,
    columns,
    data: data ?? emptyRows,
    getRowId: (lead) => lead.id,
    rowCount: totalElements,
    state: { pagination, sorting },
    onPaginationChange,
    onSortingChange,
    manualPagination: true,
    manualSorting: true,
    enableSortingRemoval: false,
    meta: { actions },
  });

  const rows = table.getRowModel().rows;
  const pageCount = Math.max(table.getPageCount(), 1);

  return (
    <div className="space-y-3">
      <div className="overflow-hidden rounded-xl border">
        <Table>
          <TableHeader>
            {table.getHeaderGroups().map((group) => (
              <TableRow key={group.id}>
                {group.headers.map((header) => {
                  const sorted = header.column.getIsSorted();
                  return (
                    <TableHead key={header.id}>
                      {header.isPlaceholder ? null : header.column.getCanSort() ? (
                        <Button
                          variant="ghost"
                          size="sm"
                          className="-ml-2"
                          onClick={header.column.getToggleSortingHandler()}
                        >
                          <table.FlexRender header={header} />
                          {sorted === "asc" ? (
                            <ArrowUpIcon />
                          ) : sorted === "desc" ? (
                            <ArrowDownIcon />
                          ) : (
                            <ArrowUpDownIcon className="text-muted-foreground" />
                          )}
                        </Button>
                      ) : (
                        <table.FlexRender header={header} />
                      )}
                    </TableHead>
                  );
                })}
              </TableRow>
            ))}
          </TableHeader>
          <TableBody>
            {loading && rows.length === 0 ? (
              Array.from({ length: 5 }, (_, index) => (
                <TableRow key={index}>
                  <TableCell colSpan={columns.length}>
                    <Skeleton className="h-6 w-full" />
                  </TableCell>
                </TableRow>
              ))
            ) : rows.length === 0 ? (
              <TableRow>
                <TableCell colSpan={columns.length} className="h-24 text-center text-muted-foreground">
                  Nenhum lead encontrado.
                </TableCell>
              </TableRow>
            ) : (
              rows.map((row) => (
                <TableRow key={row.id}>
                  {row.getAllCells().map((cell) => (
                    <TableCell key={cell.id}>
                      <table.FlexRender cell={cell} />
                    </TableCell>
                  ))}
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
      </div>
      <div className="flex flex-wrap items-center justify-between gap-2 text-sm text-muted-foreground">
        <span>
          {formatCount(totalElements, "lead", "leads")}
        </span>
        <div className="flex items-center gap-2">
          <span>
            Página {pagination.pageIndex + 1} de {pageCount}
          </span>
          <Button
            variant="outline"
            size="sm"
            onClick={() => table.previousPage()}
            disabled={!table.getCanPreviousPage()}
          >
            Anterior
          </Button>
          <Button
            variant="outline"
            size="sm"
            onClick={() => table.nextPage()}
            disabled={!table.getCanNextPage()}
          >
            Próxima
          </Button>
        </div>
      </div>
    </div>
  );
}
