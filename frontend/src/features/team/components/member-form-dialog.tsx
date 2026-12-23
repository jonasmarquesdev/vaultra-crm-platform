"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useEffect } from "react";
import { Controller, useForm } from "react-hook-form";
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
import { Field, FieldDescription, FieldError, FieldGroup, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { errorMessage } from "@/lib/api-client";
import { applyServerErrors } from "@/lib/forms";
import { roleLabels, roles } from "@/lib/labels";

import { createMember, teamKeys } from "../api";
import { JOB_TITLE_HINT, JOB_TITLE_PLACEHOLDER } from "../constants";
import { MEMBER_FORM_FIELDS, memberFormSchema, type MemberFormValues } from "../schemas";

const DEFAULTS: MemberFormValues = { name: "", email: "", password: "", role: "VENDEDOR", jobTitle: "" };

export function MemberFormDialog({ open, onOpenChange }: { open: boolean; onOpenChange: (open: boolean) => void }) {
  const queryClient = useQueryClient();
  const form = useForm<MemberFormValues>({ resolver: zodResolver(memberFormSchema), defaultValues: DEFAULTS });

  useEffect(() => {
    if (open) {
      form.reset(DEFAULTS);
    }
  }, [open, form]);

  const mutation = useMutation({
    mutationFn: createMember,
    onSuccess: async ({ member, existingAccount }) => {
      toast.success(`${member.name} foi adicionado(a) à equipe`, {
        description: existingAccount
          ? "A pessoa já tinha conta no Vaultra: ela entra com a senha que já usa, e não com a informada aqui."
          : undefined,
      });
      await queryClient.invalidateQueries({ queryKey: teamKeys.all });
      await queryClient.invalidateQueries({ queryKey: ["billing"] });
      onOpenChange(false);
    },
    onError: (error) => {
      if (!applyServerErrors(error, form.setError, MEMBER_FORM_FIELDS)) {
        toast.error(errorMessage(error));
      }
    },
  });

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Novo membro</DialogTitle>
          <DialogDescription>Cada usuário ativo ocupa um assento da assinatura.</DialogDescription>
        </DialogHeader>
        <form id="member-form" noValidate onSubmit={form.handleSubmit((values) => mutation.mutate(values))}>
          <FieldGroup>
            <Controller
              control={form.control}
              name="name"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="member-name">Nome</FieldLabel>
                  <Input {...field} id="member-name" aria-invalid={fieldState.invalid} />
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
            <Controller
              control={form.control}
              name="email"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="member-email">E-mail</FieldLabel>
                  <Input {...field} id="member-email" type="email" aria-invalid={fieldState.invalid} />
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
            <Controller
              control={form.control}
              name="password"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="member-password">Senha inicial</FieldLabel>
                  <Input
                    {...field}
                    id="member-password"
                    type="password"
                    autoComplete="new-password"
                    aria-invalid={fieldState.invalid}
                  />
                  <FieldDescription>
                    Compartilhe com o novo membro por um canal seguro. Quem já usa o Vaultra em outra empresa
                    continua com o nome e a senha que já tem.
                  </FieldDescription>
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
            <Controller
              control={form.control}
              name="role"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="member-role">Perfil</FieldLabel>
                  <Select value={field.value} onValueChange={field.onChange}>
                    <SelectTrigger id="member-role" className="w-full">
                      <SelectValue />
                    </SelectTrigger>
                    <SelectContent>
                      {roles.map((role) => (
                        <SelectItem key={role} value={role}>
                          {roleLabels[role]}
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
            <Controller
              control={form.control}
              name="jobTitle"
              render={({ field, fieldState }) => (
                <Field data-invalid={fieldState.invalid}>
                  <FieldLabel htmlFor="member-job-title">Cargo (opcional)</FieldLabel>
                  <Input
                    {...field}
                    id="member-job-title"
                    placeholder={JOB_TITLE_PLACEHOLDER}
                    aria-invalid={fieldState.invalid}
                  />
                  <FieldDescription>{JOB_TITLE_HINT}</FieldDescription>
                  <FieldError errors={[fieldState.error]} />
                </Field>
              )}
            />
          </FieldGroup>
        </form>
        <DialogFooter>
          <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
            Cancelar
          </Button>
          <Button type="submit" form="member-form" disabled={mutation.isPending}>
            {mutation.isPending ? "Salvando..." : "Adicionar"}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
