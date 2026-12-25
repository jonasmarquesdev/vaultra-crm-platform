"use client";

import {
  createColumnHelper,
  rowPaginationFeature,
  tableFeatures,
  useTable,
  type OnChangeFn,
  type PaginationState,
} from "@tanstack/react-table";

import { PersonAvatar } from "@/components/person-avatar";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { formatCurrency, formatDate, formatDateTime } from "@/lib/format";
import { clientTypeLabels, followUpKindLabels } from "@/lib/labels";
import { cn } from "@/lib/utils";
import type { CustomerSummary } from "@/types/api";

const features = tableFeatures({ rowPaginationFeature });
const helper = createColumnHelper<typeof features, CustomerSummary>();
const emptyRows: CustomerSummary[] = [];

type TableMeta = { onOpen: (customer: CustomerSummary) => void; inactiveDays: number };

export function daysAgoLabel(days: number): string {
  if (days <= 0) return "Hoje";
  if (days === 1) return "Ontem";
  return `Há ${days} dias`;
}

const columns = helper.columns([
  helper.accessor("name", {
    header: "Cliente",
    cell: ({ row, table }) => {
      const meta = table.options.meta as TableMeta;
      const customer = row.original;
      const details = [customer.interest?.name, customer.clientType && clientTypeLabels[customer.clientType]]
        .filter(Boolean)
        .join(" · ");
      return (
        <div className="flex min-w-48 items-center gap-3">
          <PersonAvatar className="size-9" name={customer.name} seed={customer.id} />
          <div>
            <button
              type="button"
              className="text-left font-medium underline-offset-4 hover:underline focus-visible:underline focus-visible:outline-none"
              onClick={(event) => {
                event.stopPropagation();
                meta.onOpen(customer);
              }}
            >
              {customer.name}
            </button>
            {details && <p className="text-xs text-muted-foreground">{details}</p>}
          </div>
        </div>
      );
    },
  }),
  helper.accessor("owner", {
    header: "Responsável",
    cell: (info) => {
      const owner = info.getValue();
      return owner ? (
        <span className="flex items-center gap-2 whitespace-nowrap">
          <PersonAvatar name={owner.name} seed={owner.id} size="sm" />
          {owner.name}
        </span>
      ) : (
        <span className="text-muted-foreground">Sem responsável</span>
      );
    },
  }),
  helper.accessor("customerSince", {
    header: "Cliente desde",
    cell: (info) => <span className="whitespace-nowrap">{formatDate(info.getValue())}</span>,
  }),
  helper.accessor("daysWithoutContact", {
    header: "Último contato",
    cell: ({ row, table }) => {
      const { inactiveDays } = table.options.meta as TableMeta;
      const customer = row.original;
      const stale = customer.daysWithoutContact >= inactiveDays;
      return (
        <div className="whitespace-nowrap">
          {stale ? (
            <Badge variant="warning">{daysAgoLabel(customer.daysWithoutContact)}</Badge>
          ) : (
            <span>{daysAgoLabel(customer.daysWithoutContact)}</span>
          )}
          <p className="text-xs text-muted-foreground">
            {customer.lastContactAt ? formatDate(customer.lastContactAt) : "Nenhum contato registrado"}
          </p>
        </div>
      );
    },
  }),
  helper.accessor("nextTask", {
    header: "Próxima tarefa",
    cell: ({ row }) => {
      const { nextTask, pendingTasks } = row.original;
      if (!nextTask) {
        return <span className="text-muted-foreground">Nenhuma</span>;
      }
      const others = pendingTasks - 1;
      return (
        <div className="max-w-64">
          <p className="truncate" title={nextTask.title}>
            {nextTask.title}
          </p>
          <p className="flex flex-wrap items-center gap-1.5 text-xs text-muted-foreground">
            <span className={cn("whitespace-nowrap", nextTask.overdue && "font-medium text-warning")}>
              {formatDateTime(nextTask.dueAt)}
            </span>
            {nextTask.kind !== "FOLLOW_UP" && <span>· {followUpKindLabels[nextTask.kind]}</span>}
            {others > 0 && <span>· +{others}</span>}
          </p>
        </div>
      );
    },
  }),
  helper.accessor("wonValue", {
    header: () => <span className="block text-right">Valor ganho</span>,
    cell: (info) => (
      <span className="block text-right whitespace-nowrap tabular-nums">{formatCurrency(info.getValue())}</span>
    ),
  }),
]);

type CustomersTableProps = {
  data: CustomerSummary[] | undefined;
  totalElements: number;
  loading: boolean;
  pagination: PaginationState;
  onPaginationChange: OnChangeFn<PaginationState>;
  /** Limite usado para destacar clientes sem contato. */
  inactiveDays: number;
  onOpen: (customer: CustomerSummary) => void;
  emptyMessage: string;
};

/** Listagem paginada no backend; a linha inteira abre o painel do cliente. */
export function CustomersTable({
  data,
  totalElements,
  loading,
  pagination,
  onPaginationChange,
  inactiveDays,
  onOpen,
  emptyMessage,
}: CustomersTableProps) {
  const table = useTable({
    features,
    columns,
    data: data ?? emptyRows,
    getRowId: (customer) => customer.id,
    rowCount: totalElements,
    state: { pagination },
    onPaginationChange,
    manualPagination: true,
    meta: { onOpen, inactiveDays } satisfies TableMeta,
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
                {group.headers.map((header) => (
                  <TableHead key={header.id}>
                    {header.isPlaceholder ? null : <table.FlexRender header={header} />}
                  </TableHead>
                ))}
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
                  {emptyMessage}
                </TableCell>
              </TableRow>
            ) : (
              rows.map((row) => (
                <TableRow key={row.id} className="cursor-pointer" onClick={() => onOpen(row.original)}>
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
          {totalElements} {totalElements === 1 ? "cliente" : "clientes"}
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
          <Button variant="outline" size="sm" onClick={() => table.nextPage()} disabled={!table.getCanNextPage()}>
            Próxima
          </Button>
        </div>
      </div>
    </div>
  );
}
