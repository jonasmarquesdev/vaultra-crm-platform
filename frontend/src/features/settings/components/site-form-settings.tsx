"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { CopyIcon, KeyRoundIcon, TriangleAlertIcon } from "lucide-react";
import { useEffect, useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { toast } from "sonner";

import { ConfirmDialog } from "@/components/confirm-dialog";
import { PageHeader } from "@/components/page-header";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from "@/components/ui/card";
import { Field, FieldContent, FieldDescription, FieldError, FieldGroup, FieldLabel } from "@/components/ui/field";
import { Skeleton } from "@/components/ui/skeleton";
import { Switch } from "@/components/ui/switch";
import { Textarea } from "@/components/ui/textarea";
import { useSession } from "@/features/auth/session-context";
import { useCatalog } from "@/features/catalog/api";
import { ApiError, errorMessage } from "@/lib/api-client";
import { applyServerErrors } from "@/lib/forms";
import type { SiteForm } from "@/types/api";

import { renewSiteFormKey, saveSiteForm, settingsKeys, useSiteForm } from "../api";
import {
  SITE_FORM_FIELDS,
  siteFormSchema,
  siteFormToValues,
  toSiteFormRequest,
  type SiteFormValues,
} from "../schemas";
import { siteFormCode } from "../site-form-code";

export function SiteFormSettings() {
  const { data: siteForm, isPending } = useSiteForm();

  return (
    <>
      <PageHeader
        title="Formulário do site"
        description="Quem preenche o formulário no seu site vira lead na hora, com a origem Site."
      />
      <div className="grid max-w-3xl gap-4">
        {isPending ? (
          <Skeleton className="h-72 w-full rounded-xl" />
        ) : (
          <>
            <SiteFormDomains siteForm={siteForm ?? null} />
            {siteForm && <SiteFormCode siteForm={siteForm} />}
          </>
        )}
      </div>
    </>
  );
}

function SiteFormDomains({ siteForm }: { siteForm: SiteForm | null }) {
  const queryClient = useQueryClient();
  const form = useForm<SiteFormValues>({
    resolver: zodResolver(siteFormSchema),
    defaultValues: siteFormToValues(siteForm),
  });

  useEffect(() => {
    form.reset(siteFormToValues(siteForm));
  }, [siteForm, form]);

  const mutation = useMutation({
    mutationFn: (values: SiteFormValues) => saveSiteForm(toSiteFormRequest(values)),
    onSuccess: (saved) => {
      toast.success(siteForm ? "Formulário do site salvo" : "Formulário criado. Copie o código abaixo");
      queryClient.setQueryData(settingsKeys.siteForm, saved);
    },
    onError: (error) => {
      if (error instanceof ApiError && error.code === "INVALID_SITE_DOMAIN") {
        form.setError("domains", { type: "server", message: error.message });
      } else if (!applyServerErrors(error, form.setError, SITE_FORM_FIELDS)) {
        toast.error(errorMessage(error));
      }
    },
  });

  return (
    <Card>
      <CardHeader>
        <CardTitle>Onde o formulário fica</CardTitle>
        <CardDescription>Só os sites desta lista podem enviar leads para a sua empresa.</CardDescription>
      </CardHeader>
      <CardContent>
        <form id="site-form" noValidate onSubmit={form.handleSubmit((values) => mutation.mutate(values))}>
          <FieldGroup>
            <Controller
              control={form.control}
              name="domains"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="site-domains">Domínios do site</FieldLabel>
                  <Textarea
                    {...field}
                    id="site-domains"
                    rows={2}
                    spellCheck={false}
                    autoCapitalize="none"
                    placeholder="exemplo.com.br"
                    aria-invalid={fieldState.invalid}
                  />
                  <FieldDescription>
                    Um por linha. O endereço com www já está incluído; outros subdomínios, como lp.exemplo.com.br, entram
                    em linhas próprias.
                  </FieldDescription>
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
            <Controller
              control={form.control}
              name="active"
              render={({ field }) => (
                <Field orientation="horizontal">
                  <FieldContent>
                    <FieldLabel htmlFor="site-active">Receber leads pelo site</FieldLabel>
                    <FieldDescription>Desligue para recusar os envios sem precisar mexer no site.</FieldDescription>
                  </FieldContent>
                  <Switch id="site-active" checked={field.value} onCheckedChange={field.onChange} />
                </Field>
              )}
            />
          </FieldGroup>
        </form>
      </CardContent>
      <CardFooter>
        <Button type="submit" form="site-form" disabled={mutation.isPending}>
          {mutation.isPending ? "Salvando..." : siteForm ? "Salvar formulário" : "Criar formulário"}
        </Button>
      </CardFooter>
    </Card>
  );
}

function SiteFormCode({ siteForm }: { siteForm: SiteForm }) {
  const queryClient = useQueryClient();
  const { me } = useSession();
  const { data: catalog } = useCatalog();
  const [confirming, setConfirming] = useState(false);

  const renewMutation = useMutation({
    mutationFn: renewSiteFormKey,
    onSuccess: (saved) => {
      queryClient.setQueryData(settingsKeys.siteForm, saved);
      setConfirming(false);
      toast.success("Chave trocada. Copie o código novo para o site");
    },
    onError: (error) => toast.error(errorMessage(error)),
  });

  const code =
    catalog &&
    siteFormCode({
      submitUrl: siteForm.submitUrl,
      companyName: me.tenant.name,
      interests: catalog.filter((item) => item.active),
    });

  async function copy() {
    try {
      await navigator.clipboard.writeText(code ?? "");
      toast.success("Código copiado");
    } catch {
      toast.error("O navegador não deixou copiar. Selecione o código e copie à mão.");
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Código do formulário</CardTitle>
        <CardDescription>
          Cole na página do site em que o formulário deve aparecer, num bloco de HTML. Se mudar os serviços ou o nome da
          empresa, copie de novo.
        </CardDescription>
      </CardHeader>
      <CardContent className="grid gap-4">
        {!siteForm.active && (
          <Alert>
            <TriangleAlertIcon />
            <AlertTitle>O formulário está desligado</AlertTitle>
            <AlertDescription>Quem tentar enviar pelo site verá que ele está fora do ar.</AlertDescription>
          </Alert>
        )}
        <Button variant="secondary" className="justify-self-start" disabled={!code} onClick={() => void copy()}>
          <CopyIcon />
          Copiar código
        </Button>
        {code ? (
          <pre
            tabIndex={0}
            aria-label="Código do formulário"
            className="max-h-80 overflow-auto rounded-lg border bg-muted p-3 font-mono text-xs outline-none focus-visible:ring-3 focus-visible:ring-ring/50"
          >
            {code}
          </pre>
        ) : (
          <Skeleton className="h-80 w-full rounded-lg" />
        )}
      </CardContent>
      <CardFooter>
        <Button variant="outline" onClick={() => setConfirming(true)}>
          <KeyRoundIcon />
          Trocar chave
        </Button>
      </CardFooter>

      <ConfirmDialog
        open={confirming}
        onOpenChange={setConfirming}
        title="Trocar a chave do formulário?"
        description="O código que já está no site para de funcionar na hora. Os leads só voltam a entrar depois que você colar o código novo. Troque se o formulário estiver recebendo spam."
        confirmLabel="Trocar chave"
        pending={renewMutation.isPending}
        onConfirm={() => renewMutation.mutate()}
      />
    </Card>
  );
}
