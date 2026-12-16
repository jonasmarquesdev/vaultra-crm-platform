"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import Link from "next/link";
import { useState } from "react";
import { Controller, useForm, useWatch, type Path } from "react-hook-form";

import { Alert, AlertDescription } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Field, FieldDescription, FieldError, FieldGroup, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { CatalogPresetPicker } from "@/features/catalog/components/catalog-preset-picker";
import { errorMessage } from "@/lib/api-client";
import { applyServerErrors } from "@/lib/forms";
import { hardNavigate } from "@/lib/navigation";

import { register } from "../api";
import { registerSchema, type RegisterValues } from "../schemas";

type TextField = "companyName" | "name" | "email" | "password";

const FIELDS: readonly TextField[] = ["companyName", "name", "email", "password"];
const SERVER_FIELDS: readonly Path<RegisterValues>[] = [...FIELDS, "catalogPreset", "catalogItems"];

const LABELS: Record<TextField, { label: string; type: string; autoComplete: string }> = {
  companyName: { label: "Nome da empresa", type: "text", autoComplete: "organization" },
  name: { label: "Seu nome", type: "text", autoComplete: "name" },
  email: { label: "E-mail", type: "email", autoComplete: "email" },
  password: { label: "Senha", type: "password", autoComplete: "new-password" },
};

export function RegisterForm() {
  const [formError, setFormError] = useState<string | null>(null);
  const form = useForm<RegisterValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: {
      companyName: "",
      name: "",
      email: "",
      password: "",
      catalogPreset: "MISTO",
      catalogItems: [],
    },
  });

  const catalogPreset = useWatch({ control: form.control, name: "catalogPreset" });

  async function onSubmit(values: RegisterValues) {
    setFormError(null);
    try {
      await register(values);
      // O administrador segue para ativar a assinatura (Stripe Checkout).
      hardNavigate("/configuracoes/assinatura?status=novo");
    } catch (error) {
      if (!applyServerErrors(error, form.setError, SERVER_FIELDS)) {
        setFormError(errorMessage(error));
      }
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-xl">Cadastre sua empresa</CardTitle>
        <CardDescription>Crie a conta da empresa e o seu acesso de administrador.</CardDescription>
      </CardHeader>
      <CardContent>
        <form onSubmit={form.handleSubmit(onSubmit)} noValidate>
          <FieldGroup>
            {formError && (
              <Alert variant="destructive">
                <AlertDescription>{formError}</AlertDescription>
              </Alert>
            )}
            {FIELDS.map((name) => (
              <Controller
                key={name}
                control={form.control}
                name={name}
                render={({ field, fieldState }) => (
                  <Field data-invalid={fieldState.invalid}>
                    <FieldLabel htmlFor={name}>{LABELS[name].label}</FieldLabel>
                    <Input
                      {...field}
                      id={name}
                      type={LABELS[name].type}
                      autoComplete={LABELS[name].autoComplete}
                      aria-invalid={fieldState.invalid}
                    />
                    {name === "password" && !fieldState.error && (
                      <FieldDescription>Mínimo de 8 caracteres.</FieldDescription>
                    )}
                    <FieldError errors={[fieldState.error]} />
                  </Field>
                )}
              />
            ))}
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
            <Button type="submit" className="w-full" disabled={form.formState.isSubmitting}>
              {form.formState.isSubmitting ? "Criando conta..." : "Criar conta"}
            </Button>
            <p className="text-center text-sm text-muted-foreground">
              Já tem conta?{" "}
              <Link href="/login" className="font-medium text-foreground underline-offset-4 hover:underline">
                Entrar
              </Link>
            </p>
          </FieldGroup>
        </form>
      </CardContent>
    </Card>
  );
}
