"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { InfoIcon } from "lucide-react";
import { useEffect } from "react";
import { Controller, useForm } from "react-hook-form";
import { toast } from "sonner";

import { PageHeader } from "@/components/page-header";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from "@/components/ui/card";
import { Field, FieldContent, FieldDescription, FieldError, FieldGroup, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { Skeleton } from "@/components/ui/skeleton";
import { Switch } from "@/components/ui/switch";
import { errorMessage } from "@/lib/api-client";
import { applyServerErrors } from "@/lib/forms";

import { saveWhatsAppChannel, settingsKeys, useWhatsAppChannel } from "../api";
import {
  WHATSAPP_FORM_FIELDS,
  channelToFormValues,
  toChannelRequest,
  whatsAppFormSchema,
  type WhatsAppFormValues,
} from "../schemas";

export function WhatsAppSettingsForm() {
  const queryClient = useQueryClient();
  const { data: channel, isPending } = useWhatsAppChannel();
  const form = useForm<WhatsAppFormValues>({
    resolver: zodResolver(whatsAppFormSchema),
    defaultValues: channelToFormValues(null),
  });

  useEffect(() => {
    if (channel !== undefined) {
      form.reset(channelToFormValues(channel));
    }
  }, [channel, form]);

  const mutation = useMutation({
    mutationFn: (values: WhatsAppFormValues) => {
      if (!channel?.hasAccessToken && !values.accessToken) {
        return Promise.reject(new Error("Informe o access token do WhatsApp."));
      }
      return saveWhatsAppChannel(toChannelRequest(values));
    },
    onSuccess: (saved) => {
      toast.success("Configuração do WhatsApp salva");
      queryClient.setQueryData(settingsKeys.whatsapp, saved);
    },
    onError: (error) => {
      if (!applyServerErrors(error, form.setError, WHATSAPP_FORM_FIELDS)) {
        toast.error(errorMessage(error));
      }
    },
  });

  return (
    <>
      <PageHeader
        title="WhatsApp Business"
        description="Número da WhatsApp Business Cloud API (Meta) usado pela caixa de atendimento."
      />
      <div className="grid max-w-3xl gap-4">
        <Alert>
          <InfoIcon />
          <AlertTitle>Como configurar</AlertTitle>
          <AlertDescription>
            <p>
              No app da Meta (developers.facebook.com), em WhatsApp › Configuração da API, copie o Phone Number ID e o
              WhatsApp Business Account ID e gere um token permanente de usuário do sistema. O webhook do app deve
              apontar para <code className="font-mono">/api/webhooks/whatsapp</code> da API do CRM, assinando o campo
              &quot;messages&quot;.
            </p>
          </AlertDescription>
        </Alert>

        {isPending ? (
          <Skeleton className="h-96 w-full rounded-xl" />
        ) : (
          <Card>
            <CardHeader>
              <CardTitle>Número conectado</CardTitle>
              <CardDescription>
                {channel ? "Edite os dados do número vinculado." : "Nenhum número configurado ainda."}
              </CardDescription>
            </CardHeader>
            <CardContent>
              <form
                id="whatsapp-form"
                noValidate
                onSubmit={form.handleSubmit((values) => mutation.mutate(values))}
              >
                <FieldGroup>
                  <div className="grid gap-4 sm:grid-cols-2">
                    <Controller
                      control={form.control}
                      name="phoneNumberId"
                      render={({ field, fieldState }) => (
                        <Field data-invalid={fieldState.invalid}>
                          <FieldLabel htmlFor="wa-phone-number-id">Phone Number ID</FieldLabel>
                          <Input {...field} id="wa-phone-number-id" aria-invalid={fieldState.invalid} />
                          <FieldError errors={[fieldState.error]} />
                        </Field>
                      )}
                    />
                    <Controller
                      control={form.control}
                      name="displayPhoneNumber"
                      render={({ field, fieldState }) => (
                        <Field data-invalid={fieldState.invalid}>
                          <FieldLabel htmlFor="wa-display-number">Número exibido</FieldLabel>
                          <Input
                            {...field}
                            id="wa-display-number"
                            placeholder="+55 11 4000-0000"
                            aria-invalid={fieldState.invalid}
                          />
                          <FieldError errors={[fieldState.error]} />
                        </Field>
                      )}
                    />
                  </div>
                  <Controller
                    control={form.control}
                    name="businessAccountId"
                    render={({ field, fieldState }) => (
                      <Field data-invalid={fieldState.invalid}>
                        <FieldLabel htmlFor="wa-waba-id">WhatsApp Business Account ID (WABA)</FieldLabel>
                        <Input {...field} id="wa-waba-id" aria-invalid={fieldState.invalid} />
                        <FieldError errors={[fieldState.error]} />
                      </Field>
                    )}
                  />
                  <Controller
                    control={form.control}
                    name="accessToken"
                    render={({ field, fieldState }) => (
                      <Field data-invalid={fieldState.invalid}>
                        <FieldLabel htmlFor="wa-token">Access token</FieldLabel>
                        <Input
                          {...field}
                          id="wa-token"
                          type="password"
                          autoComplete="off"
                          placeholder={channel?.hasAccessToken ? "•••••••• (mantido)" : ""}
                          aria-invalid={fieldState.invalid}
                        />
                        <FieldDescription>
                          Armazenado cifrado no servidor e nunca exibido. Deixe em branco para manter o atual.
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
                          <FieldLabel htmlFor="wa-active">Canal ativo</FieldLabel>
                          <FieldDescription>Desative para pausar envio e recebimento pelo CRM.</FieldDescription>
                        </FieldContent>
                        <Switch id="wa-active" checked={field.value} onCheckedChange={field.onChange} />
                      </Field>
                    )}
                  />
                </FieldGroup>
              </form>
            </CardContent>
            <CardFooter>
              <Button type="submit" form="whatsapp-form" disabled={mutation.isPending}>
                {mutation.isPending ? "Salvando..." : "Salvar configuração"}
              </Button>
            </CardFooter>
          </Card>
        )}
      </div>
    </>
  );
}
