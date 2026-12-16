"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { ArrowDownIcon, ArrowUpIcon, CheckIcon, PencilIcon, PlusIcon, TagsIcon, XIcon } from "lucide-react";
import { useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { toast } from "sonner";

import { EmptyState } from "@/components/empty-state";
import { PageHeader } from "@/components/page-header";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Field, FieldError } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { Skeleton } from "@/components/ui/skeleton";
import { Switch } from "@/components/ui/switch";
import { errorMessage } from "@/lib/api-client";
import { applyServerErrors } from "@/lib/forms";
import { cn } from "@/lib/utils";
import type { CatalogItem } from "@/types/api";

import { catalogKeys, createCatalogItem, reorderCatalog, updateCatalogItem, useCatalog } from "../api";
import { catalogItemSchema, type CatalogItemValues } from "../schemas";

/**
 * Configurações > Serviços: catálogo de interesses/serviços que aparece no cadastro de leads, no funil e no
 * dashboard. Itens não são excluídos, só desativados, para não apagar o interesse de leads antigos.
 */
export function CatalogSettings() {
  const queryClient = useQueryClient();
  const { data: items, isPending } = useCatalog();
  const [editingId, setEditingId] = useState<string | null>(null);

  const addForm = useForm<CatalogItemValues>({
    resolver: zodResolver(catalogItemSchema),
    defaultValues: { name: "" },
  });

  const refresh = () => queryClient.invalidateQueries({ queryKey: catalogKeys.all });

  const createMutation = useMutation({
    mutationFn: (values: CatalogItemValues) => createCatalogItem({ name: values.name }),
    onSuccess: async (item) => {
      toast.success(`"${item.name}" adicionado ao catálogo`);
      addForm.reset({ name: "" });
      await refresh();
    },
    onError: (error) => {
      if (!applyServerErrors(error, addForm.setError, ["name"])) {
        toast.error(errorMessage(error));
      }
    },
  });

  const updateMutation = useMutation({
    mutationFn: ({ item, name, active }: { item: CatalogItem; name?: string; active?: boolean }) =>
      updateCatalogItem(item.id, { name: name ?? item.name, active: active ?? item.active }),
    onSuccess: async (item, variables) => {
      if (variables.active !== undefined) {
        toast.success(item.active ? `"${item.name}" reativado` : `"${item.name}" desativado`);
      } else {
        toast.success("Item renomeado");
        setEditingId(null);
      }
      await refresh();
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  /** Atualização otimista: troca de posição na hora e desfaz se a API recusar. */
  const reorderMutation = useMutation({
    mutationFn: (ordered: CatalogItem[]) => reorderCatalog(ordered.map((item) => item.id)),
    onMutate: async (ordered) => {
      await queryClient.cancelQueries({ queryKey: catalogKeys.all });
      const previous = queryClient.getQueryData<CatalogItem[]>(catalogKeys.all);
      queryClient.setQueryData<CatalogItem[]>(
        catalogKeys.all,
        ordered.map((item, position) => ({ ...item, position })),
      );
      return { previous };
    },
    onError: (error, _ordered, context) => {
      if (context?.previous) {
        queryClient.setQueryData(catalogKeys.all, context.previous);
      }
      toast.error(`Não foi possível reordenar: ${errorMessage(error)}`);
    },
    onSettled: () => refresh(),
  });

  function move(index: number, offset: -1 | 1) {
    if (!items) {
      return;
    }
    const target = index + offset;
    if (target < 0 || target >= items.length) {
      return;
    }
    const ordered = [...items];
    [ordered[index], ordered[target]] = [ordered[target], ordered[index]];
    reorderMutation.mutate(ordered);
  }

  const activeCount = items?.filter((item) => item.active).length ?? 0;

  return (
    <>
      <PageHeader
        title="Serviços"
        description="Interesses e serviços oferecidos pela empresa. Aparecem no cadastro de leads, no funil e no dashboard."
      />
      <Card className="max-w-3xl">
        <CardHeader>
          <CardTitle>Catálogo de interesses</CardTitle>
          <CardDescription>
            {items
              ? `${activeCount} de ${items.length} ${items.length === 1 ? "item ativo" : "itens ativos"}. ` +
                "A ordem abaixo é a usada nos formulários e filtros."
              : "Carregando..."}
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <form
            className="flex flex-wrap items-start gap-2"
            noValidate
            onSubmit={addForm.handleSubmit((values) => createMutation.mutate(values))}
          >
            <Controller
              control={addForm.control}
              name="name"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid} className="min-w-56 flex-1">
                  <Input
                    {...field}
                    placeholder="ex.: Planejamento sucessório"
                    aria-label="Nome do novo item"
                    aria-invalid={fieldState.invalid}
                  />
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
            <Button type="submit" disabled={createMutation.isPending}>
              <PlusIcon />
              {createMutation.isPending ? "Adicionando..." : "Adicionar"}
            </Button>
          </form>

          {isPending ? (
            <div className="space-y-2">
              {Array.from({ length: 4 }, (_, index) => (
                <Skeleton key={index} className="h-12 w-full rounded-lg" />
              ))}
            </div>
          ) : !items?.length ? (
            <EmptyState
              icon={TagsIcon}
              title="Catálogo vazio"
              description="Adicione os serviços que sua consultoria oferece."
            />
          ) : (
            <ol className="divide-y rounded-lg border">
              {items.map((item, index) => (
                <li
                  key={item.id}
                  className={cn("flex items-center gap-3 px-3 py-2", !item.active && "bg-muted/40")}
                >
                  <span className="w-6 text-right text-xs text-muted-foreground tabular-nums">{index + 1}</span>
                  <div className="min-w-0 flex-1">
                    {editingId === item.id ? (
                      <RenameForm
                        item={item}
                        pending={updateMutation.isPending}
                        onCancel={() => setEditingId(null)}
                        onSave={(name) => updateMutation.mutate({ item, name })}
                      />
                    ) : (
                      <div className="flex items-center gap-2">
                        <span className={cn("truncate font-medium", !item.active && "text-muted-foreground")}>
                          {item.name}
                        </span>
                        {!item.active && <Badge variant="muted">Desativado</Badge>}
                        <Button
                          variant="ghost"
                          size="icon-sm"
                          aria-label={`Renomear ${item.name}`}
                          onClick={() => setEditingId(item.id)}
                        >
                          <PencilIcon />
                        </Button>
                      </div>
                    )}
                  </div>
                  <Switch
                    checked={item.active}
                    disabled={updateMutation.isPending}
                    onCheckedChange={(active) => updateMutation.mutate({ item, active })}
                    aria-label={item.active ? `Desativar ${item.name}` : `Reativar ${item.name}`}
                  />
                  <div className="flex">
                    <Button
                      variant="ghost"
                      size="icon-sm"
                      aria-label={`Subir ${item.name}`}
                      disabled={index === 0 || reorderMutation.isPending}
                      onClick={() => move(index, -1)}
                    >
                      <ArrowUpIcon />
                    </Button>
                    <Button
                      variant="ghost"
                      size="icon-sm"
                      aria-label={`Descer ${item.name}`}
                      disabled={index === items.length - 1 || reorderMutation.isPending}
                      onClick={() => move(index, 1)}
                    >
                      <ArrowDownIcon />
                    </Button>
                  </div>
                </li>
              ))}
            </ol>
          )}
          <p className="text-xs text-muted-foreground">
            Desativar esconde o item de novos cadastros, mas mantém o interesse dos leads que já o usam.
          </p>
        </CardContent>
      </Card>
    </>
  );
}

function RenameForm({
  item,
  pending,
  onSave,
  onCancel,
}: {
  item: CatalogItem;
  pending: boolean;
  onSave: (name: string) => void;
  onCancel: () => void;
}) {
  const form = useForm<CatalogItemValues>({
    resolver: zodResolver(catalogItemSchema),
    defaultValues: { name: item.name },
  });

  return (
    <form
      className="flex items-start gap-1"
      noValidate
      onSubmit={form.handleSubmit((values) => onSave(values.name))}
      onKeyDown={(event) => event.key === "Escape" && onCancel()}
    >
      <Controller
        control={form.control}
        name="name"
        render={({ field, fieldState }) => (
          <Field data-invalid={fieldState.invalid} className="flex-1">
            <Input {...field} autoFocus aria-label="Novo nome" aria-invalid={fieldState.invalid} className="h-8" />
            <FieldError errors={[fieldState.error]} />
          </Field>
        )}
      />
      <Button type="submit" size="icon-sm" aria-label="Salvar nome" disabled={pending}>
        <CheckIcon />
      </Button>
      <Button type="button" variant="ghost" size="icon-sm" aria-label="Cancelar" onClick={onCancel}>
        <XIcon />
      </Button>
    </form>
  );
}
