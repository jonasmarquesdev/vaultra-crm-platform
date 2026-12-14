"use client";

import { ShieldAlertIcon } from "lucide-react";
import type { ReactNode } from "react";

import { EmptyState } from "@/components/empty-state";
import { useSession } from "@/features/auth/session-context";

/** Conteúdo restrito ao ADMIN_EMPRESA. O backend também valida o perfil em cada endpoint. */
export function AdminOnly({ children }: { children: ReactNode }) {
  const { isAdmin } = useSession();
  if (!isAdmin) {
    return (
      <EmptyState
        icon={ShieldAlertIcon}
        title="Acesso restrito"
        description="Esta área é exclusiva do administrador da empresa."
      />
    );
  }
  return children;
}
