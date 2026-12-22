"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { Controller, useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";

import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Field, FieldError, FieldGroup, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { CatalogPresetPicker } from "@/features/catalog/components/catalog-preset-picker";
import { errorMessage } from "@/lib/api-client";
import { applyServerErrors } from "@/lib/forms";
import { hardNavigate } from "@/lib/navigation";

import { createTenant } from "../api";
import { createTenantSchema, type CreateTenantValues } from "../schemas";

const SERVER_FIELDS = ["companyName", "catalogPreset", "catalogItems"] as const;

type CreateTenantDialogProps = { open: boolean; onOpenChange: (open: boolean) => void };

export function CreateTenantDialog({ open, onOpenChange }: CreateTenantDialogProps) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>Criar empresa</DialogTitle>
          <DialogDescription>
            Você será o administrador. Ela terá equipe, dados e assinatura próprios.
          </DialogDescription>
        </DialogHeader>
        <CreateTenantForm onCancel={() => onOpenChange(false)} />
      </DialogContent>
    </Dialog>
  );
}

/** Separado do diálogo: monta a cada abertura, então o formulário sempre começa vazio. */
function CreateTenantForm({ onCancel }: { onCancel: () => void }) {
  const form = useForm<CreateTenantValues>({
    resolver: zodResolver(createTenantSchema),
    defaultValues: { companyName: "", catalogPreset: "MISTO", catalogItems: [] },
  });
  const catalogPreset = useWatch({ control: form.control, name: "catalogPreset" });

  const mutation = useMutation({
    mutationFn: createTenant,
    // A sessão já é a da empresa nova: recarrega, como na troca, e segue para ativar a assinatura.
    onSuccess: () => hardNavigate("/configuracoes/assinatura?status=novo"),
    onError: (error) => {
      if (!applyServerErrors(error, form.setError, SERVER_FIELDS)) {
        toast.error(errorMessage(error));
      }
    },
  });
  // Continua ocupado depois do sucesso, até a página recarregar.
  const creating = mutation.isPending || mutation.isSuccess;

  return (
    <>
      <form id="create-tenant-form" noValidate onSubmit={form.handleSubmit((values) => mutation.mutate(values))}>
        <FieldGroup>
          <Controller
            control={form.control}
            name="companyName"
            render={({ field, fieldState }) => (
              <Field data-invalid={fieldState.invalid}>
                <FieldLabel htmlFor="new-tenant-name">Nome da empresa</FieldLabel>
                <Input
                  {...field}
                  id="new-tenant-name"
                  autoComplete="organization"
                  aria-invalid={fieldState.invalid}
                />
                <FieldError errors={[fieldState.error]} />
              </Field>
            )}
          />
          <Controller
            control={form.control}
            name="catalogItems"
            render={({ field, fieldState }) => (
              <CatalogPresetPicker
                preset={catalogPreset}
                items={field.value}
                onPresetChange={(preset) => {
                  // Trocar a área volta para as sugestões dela (lista vazia = sugestões do preset).
                  form.setValue("catalogPreset", preset);
                  field.onChange([]);
                }}
                onItemsChange={field.onChange}
                error={fieldState.error?.message}
              />
            )}
          />
        </FieldGroup>
      </form>
      <DialogFooter>
        <Button type="button" variant="outline" onClick={onCancel} disabled={creating}>
          Cancelar
        </Button>
        <Button type="submit" form="create-tenant-form" disabled={creating}>
          {creating ? "Criando empresa..." : "Criar empresa"}
        </Button>
      </DialogFooter>
    </>
  );
}
