"use client";

import type { PaginationState } from "@tanstack/react-table";
import { SearchIcon } from "lucide-react";
import { useState } from "react";

import { PageHeader } from "@/components/page-header";
import { InputGroup, InputGroupAddon, InputGroupInput } from "@/components/ui/input-group";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { useSession } from "@/features/auth/session-context";
import { InterestSelect } from "@/features/catalog/components/interest-select";
import { NO_INTEREST } from "@/features/catalog/constants";
import { useDebouncedValue } from "@/hooks/use-debounced-value";
import type { CustomerSort, LeadRef } from "@/types/api";

import { useCustomers, useRetentionSummary } from "../api";
import { useCustomersRealtime } from "../use-customers-realtime";
import { CustomerDetailSheet } from "./customer-detail-sheet";
import { CustomersTable } from "./customers-table";
import { RetentionOverview } from "./retention-overview";

const ALL = "all";
const PAGE_SIZE = 20;
/** Limite padrão do indicador "sem contato" quando o filtro de inatividade não está aplicado. */
const DEFAULT_INACTIVE_DAYS = 60;
const INACTIVITY_OPTIONS = [30, 60, 90, 180];

const SORT_OPTIONS: { value: CustomerSort; label: string }[] = [
  { value: "LAST_CONTACT", label: "Sem contato há mais tempo" },
  { value: "NEXT_TASK", label: "Próxima tarefa" },
  { value: "CUSTOMER_SINCE", label: "Clientes mais recentes" },
  { value: "NAME", label: "Nome (A–Z)" },
];

export function CustomersView() {
  useCustomersRealtime();
  const { isAdmin } = useSession();

  const [search, setSearch] = useState("");
  const [interestId, setInterestId] = useState<string>(NO_INTEREST);
  const [inactive, setInactive] = useState<string>(ALL);
  const [sort, setSort] = useState<CustomerSort>("LAST_CONTACT");
  const [pagination, setPagination] = useState<PaginationState>({ pageIndex: 0, pageSize: PAGE_SIZE });
  const [selected, setSelected] = useState<LeadRef | null>(null);
  const [sheetOpen, setSheetOpen] = useState(false);

  const debouncedSearch = useDebouncedValue(search);
  const inactiveDays = inactive === ALL ? undefined : Number(inactive);
  const threshold = inactiveDays ?? DEFAULT_INACTIVE_DAYS;
  const filtered = debouncedSearch !== "" || interestId !== NO_INTEREST || inactiveDays !== undefined;

  const { data, isFetching } = useCustomers({
    search: debouncedSearch || undefined,
    interestId: interestId === NO_INTEREST ? undefined : interestId,
    inactiveDays,
    sort,
    page: pagination.pageIndex,
    size: pagination.pageSize,
  });
  const { data: summary } = useRetentionSummary(threshold);

  const resetPage = () => setPagination((current) => ({ ...current, pageIndex: 0 }));

  const openCustomer = ({ id, name }: LeadRef) => {
    setSelected({ id, name });
    setSheetOpen(true);
  };

  return (
    <>
      <PageHeader
        title="Clientes"
        description={
          isAdmin
            ? "Pós-venda e retenção: histórico de contato e tarefas de acompanhamento de quem já fechou negócio."
            : "Seus clientes e os ainda sem responsável: histórico de contato e tarefas de acompanhamento."
        }
      />

      <div className="space-y-6">
        <RetentionOverview
          summary={summary}
          isAdmin={isAdmin}
          onOpenCustomer={openCustomer}
          onShowWithoutContact={() => {
            setInactive(String(threshold));
            setSort("LAST_CONTACT");
            resetPage();
          }}
        />

        <div>
          <div className="mb-4 flex flex-wrap items-center gap-2">
            <InputGroup className="w-full sm:w-72">
              <InputGroupAddon>
                <SearchIcon />
              </InputGroupAddon>
              <InputGroupInput
                placeholder="Buscar por nome, e-mail ou telefone"
                value={search}
                onChange={(event) => {
                  setSearch(event.target.value);
                  resetPage();
                }}
              />
            </InputGroup>
            <InterestSelect
              mode="filter"
              ariaLabel="Filtrar por interesse"
              className="w-48"
              value={interestId}
              onValueChange={(value) => {
                setInterestId(value);
                resetPage();
              }}
              emptyLabel="Todos os interesses"
            />
            <Select
              value={inactive}
              onValueChange={(value) => {
                setInactive(value);
                resetPage();
              }}
            >
              <SelectTrigger className="w-52" aria-label="Filtrar por tempo sem contato">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value={ALL}>Qualquer último contato</SelectItem>
                {INACTIVITY_OPTIONS.map((days) => (
                  <SelectItem key={days} value={String(days)}>
                    Sem contato há +{days} dias
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
            <Select
              value={sort}
              onValueChange={(value) => {
                setSort(value as CustomerSort);
                resetPage();
              }}
            >
              <SelectTrigger className="w-56" aria-label="Ordenar por">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {SORT_OPTIONS.map((option) => (
                  <SelectItem key={option.value} value={option.value}>
                    {option.label}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>

          <CustomersTable
            data={data?.content}
            totalElements={data?.totalElements ?? 0}
            loading={isFetching}
            pagination={pagination}
            onPaginationChange={setPagination}
            inactiveDays={threshold}
            onOpen={openCustomer}
            emptyMessage={
              filtered
                ? "Nenhum cliente encontrado com esses filtros."
                : "Nenhum cliente ainda. Um lead vira cliente quando uma oportunidade dele é marcada como ganha."
            }
          />
        </div>
      </div>

      <CustomerDetailSheet open={sheetOpen} onOpenChange={setSheetOpen} customer={selected} />
    </>
  );
}
