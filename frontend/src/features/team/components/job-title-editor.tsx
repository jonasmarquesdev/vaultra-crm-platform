"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { PencilIcon } from "lucide-react";
import { useState } from "react";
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
import { Field, FieldDescription, FieldError, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { meQueryKey } from "@/features/auth/api";
import { errorMessage } from "@/lib/api-client";
import { applyServerErrors } from "@/lib/forms";
import { cn } from "@/lib/utils";
import type { Member } from "@/types/api";

import { teamKeys, updateMember } from "../api";
import { JOB_TITLE_HINT, JOB_TITLE_PLACEHOLDER } from "../constants";
import { jobTitleFormSchema, type JobTitleFormValues } from "../schemas";

/** Cargo do membro na tabela da equipe, com o botão que abre a edição. */
export function JobTitleEditor({ member }: { member: Member }) {
  const [open, setOpen] = useState(false);

  return (
    <div className="flex items-center gap-1">
      <span className={cn("truncate", !member.jobTitle && "text-muted-foreground")}>
        {member.jobTitle ?? "Sem cargo"}
      </span>
      <Button
        type="button"
        variant="ghost"
        size="icon-sm"
        aria-label={`Editar cargo de ${member.name}`}
        onClick={() => setOpen(true)}
      >
        <PencilIcon />
      </Button>
      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent className="sm:max-w-md">
          <DialogHeader>
            <DialogTitle>Editar cargo</DialogTitle>
            <DialogDescription>{member.name}</DialogDescription>
          </DialogHeader>
          <JobTitleForm member={member} onClose={() => setOpen(false)} />
        </DialogContent>
      </Dialog>
    </div>
  );
}

/** Separado do diálogo: monta a cada abertura, então começa sempre com o cargo atual. */
function JobTitleForm({ member, onClose }: { member: Member; onClose: () => void }) {
  const queryClient = useQueryClient();
  const form = useForm<JobTitleFormValues>({
    resolver: zodResolver(jobTitleFormSchema),
    defaultValues: { jobTitle: member.jobTitle ?? "" },
  });

  const mutation = useMutation({
    mutationFn: (values: JobTitleFormValues) => updateMember(member.id, values),
    onSuccess: async (updated) => {
      toast.success(updated.jobTitle ? `Cargo de ${updated.name} salvo` : `Cargo de ${updated.name} removido`);
      await queryClient.invalidateQueries({ queryKey: teamKeys.members });
      // O administrador pode editar o próprio cargo, que aparece no rodapé da barra lateral.
      await queryClient.invalidateQueries({ queryKey: meQueryKey });
      onClose();
    },
    onError: (error) => {
      if (!applyServerErrors(error, form.setError, ["jobTitle"])) {
        toast.error(errorMessage(error));
      }
    },
  });

  return (
    <>
      <form id="job-title-form" noValidate onSubmit={form.handleSubmit((values) => mutation.mutate(values))}>
        <Controller
          control={form.control}
          name="jobTitle"
          render={({ field, fieldState }) => (
            <Field data-invalid={fieldState.invalid}>
              <FieldLabel htmlFor="job-title">Cargo</FieldLabel>
              <Input
                {...field}
                id="job-title"
                autoComplete="organization-title"
                placeholder={JOB_TITLE_PLACEHOLDER}
                aria-invalid={fieldState.invalid}
              />
              <FieldDescription>{JOB_TITLE_HINT} Deixe vazio para remover.</FieldDescription>
              <FieldError errors={[fieldState.error]} />
            </Field>
          )}
        />
      </form>
      <DialogFooter>
        <Button type="button" variant="outline" onClick={onClose}>
          Cancelar
        </Button>
        <Button type="submit" form="job-title-form" disabled={mutation.isPending}>
          {mutation.isPending ? "Salvando..." : "Salvar"}
        </Button>
      </DialogFooter>
    </>
  );
}
