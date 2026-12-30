"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { InfoIcon, SendIcon } from "lucide-react";
import { Controller, useForm } from "react-hook-form";
import { toast } from "sonner";
import { z } from "zod";

import { Alert, AlertDescription } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { Field, FieldError, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip";
import { errorMessage } from "@/lib/api-client";
import type { ConversationSummary, SendMessageRequest } from "@/types/api";

import { sendMessage, upsertMessage } from "../api";

const textSchema = z.object({
  body: z.string().trim().min(1, "Digite uma mensagem").max(4096),
});

const templateSchema = z.object({
  templateName: z
    .string()
    .trim()
    .min(1, "Informe o nome do template")
    .regex(/^[a-z0-9_]+$/, "Use o nome do template aprovado (letras minúsculas, números e _)"),
  languageCode: z.string().regex(/^[a-z]{2}(_[A-Z]{2})?$/, "Ex.: pt_BR"),
});

type TextValues = z.infer<typeof textSchema>;
type TemplateValues = z.infer<typeof templateSchema>;

function useSend(conversationId: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body: SendMessageRequest) => sendMessage(conversationId, body),
    onSuccess: (message) => {
      upsertMessage(queryClient, message);
      if (message.status === "FAILED") {
        toast.error(message.errorMessage ?? "O WhatsApp recusou a mensagem.");
      }
    },
    onError: (error) => toast.error(errorMessage(error)),
  });
}

function TextComposer({ conversationId }: { conversationId: string }) {
  const send = useSend(conversationId);
  const form = useForm<TextValues>({ resolver: zodResolver(textSchema), defaultValues: { body: "" } });

  const submit = form.handleSubmit((values) => {
    // O Enter não passa pelo botão desabilitado: sem isto, apertar duas vezes manda a mensagem repetida.
    if (send.isPending) return;
    send.mutate({ type: "TEXT", body: values.body }, { onSuccess: () => form.reset({ body: "" }) });
  });

  return (
    <form onSubmit={submit} className="flex items-end gap-2" noValidate>
      <Controller
        control={form.control}
        name="body"
        render={({ field, fieldState }) => (
          <Textarea
            {...field}
            rows={1}
            placeholder="Escreva uma mensagem"
            className="max-h-40 min-h-11 resize-none py-2.5"
            aria-invalid={fieldState.invalid}
            onKeyDown={(event) => {
              if (event.key === "Enter" && !event.shiftKey) {
                event.preventDefault();
                event.currentTarget.form?.requestSubmit();
              }
            }}
          />
        )}
      />
      <Tooltip>
        <TooltipTrigger asChild>
          <Button
            type="submit"
            size="icon"
            className="size-11 rounded-full"
            disabled={send.isPending}
            aria-label="Enviar mensagem"
          >
            <SendIcon />
          </Button>
        </TooltipTrigger>
        <TooltipContent>Enter envia, Shift+Enter quebra linha</TooltipContent>
      </Tooltip>
    </form>
  );
}

function TemplateComposer({ conversationId }: { conversationId: string }) {
  const send = useSend(conversationId);
  const form = useForm<TemplateValues>({
    resolver: zodResolver(templateSchema),
    defaultValues: { templateName: "", languageCode: "pt_BR" },
  });

  const submit = form.handleSubmit((values) =>
    send.mutate(
      { type: "TEMPLATE", ...values },
      { onSuccess: () => form.reset({ templateName: "", languageCode: values.languageCode }) },
    ),
  );

  return (
    <form onSubmit={submit} className="space-y-3" noValidate>
      <Alert>
        <InfoIcon />
        <AlertDescription>
          Fora da janela de 24h<span className="@max-md:hidden"> desde a última mensagem do cliente</span>, o
          WhatsApp só aceita templates aprovados pela Meta.
        </AlertDescription>
      </Alert>
      <div className="flex flex-wrap items-end gap-2">
        <Controller
          control={form.control}
          name="templateName"
          render={({ field, fieldState }) => (
            <Field data-invalid={fieldState.invalid} className="min-w-[min(12rem,100%)] flex-1">
              <FieldLabel htmlFor="template-name">Template</FieldLabel>
              <Input {...field} id="template-name" placeholder="ex.: retomada_atendimento" />
              <FieldError errors={[fieldState.error]} />
            </Field>
          )}
        />
        <Controller
          control={form.control}
          name="languageCode"
          render={({ field, fieldState }) => (
            <Field data-invalid={fieldState.invalid} className="w-28">
              <FieldLabel htmlFor="template-language">Idioma</FieldLabel>
              <Input {...field} id="template-language" />
              <FieldError errors={[fieldState.error]} />
            </Field>
          )}
        />
        <Button type="submit" disabled={send.isPending}>
          <SendIcon />
          Enviar template
        </Button>
      </div>
    </form>
  );
}

type MessageComposerProps = {
  conversation: ConversationSummary;
  /** Começou ou parou de escrever. Pode repetir o mesmo valor a cada tecla. */
  onTypingChange: (typing: boolean) => void;
};

export function MessageComposer({ conversation, onTypingChange }: MessageComposerProps) {
  // Em tela baixa, a área de envio rola em vez de passar do painel e esconder o botão.
  return (
    <div
      className="overflow-y-auto border-t p-3"
      onInput={(event) => onTypingChange((event.target as HTMLInputElement).value.trim() !== "")}
      onSubmit={() => onTypingChange(false)}
    >
      {conversation.status === "CLOSED" && (
        <p className="mb-2 text-xs text-muted-foreground">
          Conversa encerrada. Ao enviar mensagem, ela reabre.
        </p>
      )}
      {!conversation.assignee && (
        <p className="mb-2 text-xs text-muted-foreground">
          Quem responder primeiro fica responsável pela conversa{conversation.lead && " e pelo lead"}.
        </p>
      )}
      {conversation.canSendFreeText ? (
        <TextComposer key={conversation.id} conversationId={conversation.id} />
      ) : (
        <TemplateComposer key={conversation.id} conversationId={conversation.id} />
      )}
    </div>
  );
}
