"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import type { PaginationState, SortingState } from "@tanstack/react-table";
import { PlusIcon, SearchIcon } from "lucide-react";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useState } from "react";
import { toast } from "sonner";

import { ConfirmDialog } from "@/components/confirm-dialog";
import { FilterTrigger } from "@/components/filter-trigger";
import { PageHeader } from "@/components/page-header";
import { Button } from "@/components/ui/button";
import { InputGroup, InputGroupAddon, InputGroupInput } from "@/components/ui/input-group";
import { Select, SelectContent, SelectItem } from "@/components/ui/select";
import { useSession } from "@/features/auth/session-context";
import { InterestSelect } from "@/features/catalog/components/interest-select";
import { NO_INTEREST } from "@/features/catalog/constants";
import { startConversation } from "@/features/inbox/api";
import { UserSelect } from "@/features/team/components/user-select";
import { NO_USER } from "@/features/team/constants";
import { useDebouncedValue } from "@/hooks/use-debounced-value";
import { errorMessage } from "@/lib/api-client";
import { formatCount } from "@/lib/format";
import { leadSourceLabels, leadSources, leadStatusLabels, leadStatuses } from "@/lib/labels";
import type { Lead, LeadSource, LeadStatus, LeadSummary } from "@/types/api";

import { deleteLead, leadKeys, useLead, useLeads, useLeadSummary } from "../api";
import { LeadFormSheet } from "./lead-form-sheet";
import { LeadsTable } from "./leads-table";

const ALL = "all";
const PAGE_SIZE = 20;

/** Quem não é administrador vê só os próprios leads e os sem responsável: o total diz isso. */
function describeLeads({ total, newLast30Days }: LeadSummary, isAdmin: boolean): string {
  const scope = isAdmin ? "" : ", seus ou sem responsável";
  return `${formatCount(total, "lead", "leads")}${scope} · ${formatCount(newLast30Days, "novo", "novos")} nos últimos 30 dias`;
}

export function LeadsView() {
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const { isAdmin } = useSession();
  const queryClient = useQueryClient();

  // "?lead=<id>" (ex.: link vindo do atendimento) abre o lead direto no formulário de edição.
  const linkedLeadId = searchParams.get("lead");
  const { data: linkedLead } = useLead(linkedLeadId);

  const [search, setSearch] = useState("");
  const [status, setStatus] = useState<LeadStatus | typeof ALL>(ALL);
  const [source, setSource] = useState<LeadSource | typeof ALL>(ALL);
  const [ownerId, setOwnerId] = useState<string>(NO_USER);
  const [interestId, setInterestId] = useState<string>(NO_INTEREST);
  const [pagination, setPagination] = useState<PaginationState>({ pageIndex: 0, pageSize: PAGE_SIZE });
  const [sorting, setSorting] = useState<SortingState>([{ id: "createdAt", desc: true }]);
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<Lead | null>(null);
  const [deleting, setDeleting] = useState<Lead | null>(null);

  const debouncedSearch = useDebouncedValue(search);
  const sort = sorting[0] ? `${sorting[0].id},${sorting[0].desc ? "desc" : "asc"}` : undefined;

  const { data, isPending, isPlaceholderData } = useLeads({
    search: debouncedSearch || undefined,
    searchInterest: debouncedSearch ? true : undefined,
    status: status === ALL ? undefined : status,
    source: source === ALL ? undefined : source,
    ownerId: ownerId === NO_USER ? undefined : ownerId,
    interestId: interestId === NO_INTEREST ? undefined : interestId,
    page: pagination.pageIndex,
    size: pagination.pageSize,
    sort,
  });

  // A lista muda ao vivo: se a última página deixar de existir, volta para a que passou a ser a última.
  const lastPage = data && !isPlaceholderData ? Math.max(data.totalPages - 1, 0) : null;
  if (lastPage !== null && pagination.pageIndex > lastPage) {
    setPagination({ ...pagination, pageIndex: lastPage });
  }

  const { data: summary, isPending: summaryPending } = useLeadSummary();

  const resetPage = () => setPagination((current) => ({ ...current, pageIndex: 0 }));

  const removeMutation = useMutation({
    mutationFn: (lead: Lead) => deleteLead(lead.id),
    onSuccess: async () => {
      toast.success("Lead excluído");
      setDeleting(null);
      await queryClient.invalidateQueries({ queryKey: leadKeys.all });
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  const conversationMutation = useMutation({
    mutationFn: (lead: Lead) => startConversation(lead.id),
    onSuccess: (conversation) => router.push(`/atendimento?c=${conversation.id}`),
    onError: (error) => toast.error(errorMessage(error)),
  });

  return (
    <>
      <PageHeader
        title="Leads"
        description={summaryPending ? "Carregando..." : summary && describeLeads(summary, isAdmin)}
        actions={
          <Button
            onClick={() => {
              setEditing(null);
              setFormOpen(true);
            }}
          >
            <PlusIcon />
            Novo lead
          </Button>
        }
      />

      <div className="mb-4 flex flex-wrap items-center gap-2">
        <InputGroup className="w-full sm:w-90">
          <InputGroupAddon>
            <SearchIcon />
          </InputGroupAddon>
          <InputGroupInput
            placeholder="Buscar por nome, e-mail, telefone ou interesse"
            value={search}
            onChange={(event) => {
              setSearch(event.target.value);
              resetPage();
            }}
          />
        </InputGroup>
        <Select
          value={status}
          onValueChange={(value) => {
            setStatus(value as LeadStatus | typeof ALL);
            resetPage();
          }}
        >
          <FilterTrigger label="Status" />
          <SelectContent>
            <SelectItem value={ALL}>Todos</SelectItem>
            {leadStatuses.map((item) => (
              <SelectItem key={item} value={item}>
                {leadStatusLabels[item]}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <Select
          value={source}
          onValueChange={(value) => {
            setSource(value as LeadSource | typeof ALL);
            resetPage();
          }}
        >
          <FilterTrigger label="Origem" />
          <SelectContent>
            <SelectItem value={ALL}>Todas</SelectItem>
            {leadSources.map((item) => (
              <SelectItem key={item} value={item}>
                {leadSourceLabels[item]}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
        <InterestSelect
          mode="filter"
          filterLabel="Interesse"
          value={interestId}
          onValueChange={(value) => {
            setInterestId(value);
            resetPage();
          }}
          emptyLabel="Todos"
        />
        {isAdmin && (
          <UserSelect
            mode="filter"
            filterLabel="Responsável"
            value={ownerId}
            onValueChange={(value) => {
              setOwnerId(value);
              resetPage();
            }}
            emptyLabel="Todos"
          />
        )}
      </div>

      <LeadsTable
        data={data?.content}
        totalElements={data?.totalElements ?? 0}
        loading={isPending || isPlaceholderData}
        pagination={pagination}
        onPaginationChange={setPagination}
        sorting={sorting}
        onSortingChange={(updater) => {
          setSorting(updater);
          resetPage();
        }}
        actions={{
          onEdit: (lead) => {
            setEditing(lead);
            setFormOpen(true);
          },
          onDelete: setDeleting,
          onOpenConversation: (lead) => conversationMutation.mutate(lead),
        }}
      />

      <LeadFormSheet
        open={formOpen || linkedLead !== undefined}
        onOpenChange={(open) => {
          setFormOpen(open);
          if (!open && linkedLeadId) {
            router.replace(pathname, { scroll: false });
          }
        }}
        lead={linkedLead ?? editing}
      />

      <ConfirmDialog
        open={deleting !== null}
        onOpenChange={(open) => !open && setDeleting(null)}
        title="Excluir lead?"
        description={
          <>
            O lead <strong>{deleting?.name}</strong> será excluído com as oportunidades, tarefas e o histórico vinculados.
            Esta ação não pode ser desfeita.
          </>
        }
        pending={removeMutation.isPending}
        onConfirm={() => deleting && removeMutation.mutate(deleting)}
      />
    </>
  );
}
