"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { Controller, useForm } from "react-hook-form";
import { toast } from "sonner";

import { PageHeader } from "@/components/page-header";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from "@/components/ui/card";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { meQueryKey } from "@/features/auth/api";
import { useSession } from "@/features/auth/session-context";
import { errorMessage } from "@/lib/api-client";
import { applyServerErrors } from "@/lib/forms";
import { UF_NAMES, UFS } from "@/lib/location";
import type { MeResponse } from "@/types/api";

import { saveCompany } from "../api";
import {
  COMPANY_FORM_FIELDS,
  NO_STATE,
  companyFormSchema,
  companyToFormValues,
  toCompanyRequest,
  type CompanyFormValues,
} from "../schemas";

export function CompanySettingsForm() {
  const queryClient = useQueryClient();
  const { me } = useSession();
  const form = useForm<CompanyFormValues>({
    resolver: zodResolver(companyFormSchema),
    defaultValues: companyToFormValues(me.tenant),
  });

  const mutation = useMutation({
    mutationFn: (values: CompanyFormValues) => saveCompany(toCompanyRequest(values)),
    onSuccess: (saved) => {
      toast.success("Dados da empresa salvos");
      form.reset(companyToFormValues(saved));
      queryClient.setQueryData<MeResponse>(
        meQueryKey,
        (current) => current && { ...current, tenant: { ...current.tenant, ...saved } },
      );
    },
    onError: (error) => {
      if (!applyServerErrors(error, form.setError, COMPANY_FORM_FIELDS)) {
        toast.error(errorMessage(error));
      }
    },
  });

  return (
    <>
      <PageHeader title="Empresa" description="Dados da empresa que aparecem para toda a equipe." />
      <Card className="max-w-3xl">
        <CardHeader>
          <CardTitle>{me.tenant.name}</CardTitle>
          <CardDescription>A cidade aparece sob o nome da empresa, na barra lateral.</CardDescription>
        </CardHeader>
        <CardContent>
          <form
            id="company-form"
            noValidate
            onSubmit={form.handleSubmit((values) => mutation.mutate(values))}
            className="grid gap-4 sm:grid-cols-2"
          >
            <Controller
              control={form.control}
              name="city"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="company-city">Cidade</FieldLabel>
                  <Input
                    {...field}
                    id="company-city"
                    autoComplete="address-level2"
                    placeholder="São Paulo"
                    aria-invalid={fieldState.invalid}
                  />
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
            <Controller
              control={form.control}
              name="state"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="company-state">Estado</FieldLabel>
                  <Select value={field.value} onValueChange={field.onChange}>
                    <SelectTrigger id="company-state" className="w-full" aria-invalid={fieldState.invalid}>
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
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
          </form>
        </CardContent>
        <CardFooter>
          <Button type="submit" form="company-form" disabled={mutation.isPending}>
            {mutation.isPending ? "Salvando..." : "Salvar dados"}
          </Button>
        </CardFooter>
      </Card>
    </>
  );
}
