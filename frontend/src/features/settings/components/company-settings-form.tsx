"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { Controller, useForm } from "react-hook-form";
import { toast } from "sonner";

import { PageHeader } from "@/components/page-header";
import { StateSelect } from "@/components/state-select";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from "@/components/ui/card";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { meQueryKey } from "@/features/auth/api";
import { useSession } from "@/features/auth/session-context";
import { errorMessage } from "@/lib/api-client";
import { applyServerErrors } from "@/lib/forms";
import { fromCityStateValues, toCityStateValues } from "@/lib/location-schema";
import type { MeResponse } from "@/types/api";

import { saveCompany } from "../api";
import { COMPANY_FORM_FIELDS, companyFormSchema, type CompanyFormValues } from "../schemas";

export function CompanySettingsForm() {
  const queryClient = useQueryClient();
  const { me } = useSession();
  const form = useForm<CompanyFormValues>({
    resolver: zodResolver(companyFormSchema),
    defaultValues: toCityStateValues(me.tenant),
  });

  const mutation = useMutation({
    mutationFn: (values: CompanyFormValues) => saveCompany(fromCityStateValues(values)),
    onSuccess: (saved) => {
      toast.success("Dados da empresa salvos");
      form.reset(toCityStateValues(saved));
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
                  <StateSelect
                    id="company-state"
                    value={field.value}
                    onValueChange={field.onChange}
                    invalid={fieldState.invalid}
                  />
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
