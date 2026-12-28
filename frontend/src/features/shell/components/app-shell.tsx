"use client";

import { ServerCrashIcon } from "lucide-react";
import { usePathname } from "next/navigation";
import type { ReactNode } from "react";

import { EmptyState } from "@/components/empty-state";
import { Button } from "@/components/ui/button";
import { Separator } from "@/components/ui/separator";
import { SidebarInset, SidebarProvider, SidebarTrigger } from "@/components/ui/sidebar";
import { Skeleton } from "@/components/ui/skeleton";
import { useMe } from "@/features/auth/api";
import { SessionProvider } from "@/features/auth/session-context";
import { useSessionSync } from "@/features/auth/session-sync";
import { GlobalSearch } from "@/features/search/components/global-search";
import { useInboxRealtime } from "@/features/inbox/use-inbox-realtime";
import { useLeadsRealtime } from "@/features/leads/use-leads-realtime";
import { NotificationBell } from "@/features/notifications/components/notification-bell";
import { RealtimeProvider } from "@/features/realtime/realtime-provider";
import { ApiError, errorMessage } from "@/lib/api-client";
import type { MeResponse } from "@/types/api";

import { titleForPath } from "../navigation";
import { AppBreadcrumb } from "./app-breadcrumb";
import { AppSidebar } from "./app-sidebar";
import { DeletedTenantScreen } from "./deleted-tenant-screen";
import { SubscriptionBanner } from "./subscription-banner";
import { HeaderUserMenu } from "./user-menu";

function ShellSkeleton() {
  return (
    <div className="flex min-h-svh">
      <div className="hidden w-64 border-r border-sidebar-border bg-sidebar p-4 md:block">
        <Skeleton className="mb-6 h-10 w-full bg-sidebar-accent" />
        {Array.from({ length: 6 }, (_, index) => (
          <Skeleton key={index} className="mb-2 h-8 w-full bg-sidebar-accent" />
        ))}
      </div>
      <div className="flex-1 p-6">
        <Skeleton className="mb-6 h-8 w-48" />
        <Skeleton className="h-64 w-full" />
      </div>
    </div>
  );
}

/** Mantém atualizado, em qualquer tela, o que vale para o app inteiro. Só mostra avisos rápidos. */
function AppSync({ me }: { me: MeResponse }) {
  useSessionSync(me);
  useInboxRealtime();
  useLeadsRealtime();
  return null;
}

/**
 * Estrutura autenticada: carrega o usuário atual (GET /auth/me), abre a conexão de tempo real e monta sidebar,
 * cabeçalho e banner de assinatura. Com a empresa excluída, mostra só a tela para restaurá-la. Erros 401 são tratados globalmente (redireciona ao login).
 */
export function AppShell({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const { data: me, isPending, error, refetch } = useMe();

  if (error && !(error instanceof ApiError && error.isUnauthorized)) {
    return (
      <div className="flex min-h-svh items-center justify-center p-6">
        <EmptyState
          icon={ServerCrashIcon}
          title="Não foi possível carregar o CRM"
          description={errorMessage(error)}
          action={<Button onClick={() => void refetch()}>Tentar novamente</Button>}
        />
      </div>
    );
  }

  if (isPending || !me) {
    return <ShellSkeleton />;
  }

  if (me.tenant.purgeAt) {
    return <DeletedTenantScreen me={me} />;
  }

  return (
    <SessionProvider me={me}>
      <RealtimeProvider>
        <AppSync me={me} />
        <SidebarProvider>
          <AppSidebar me={me} />
          <SidebarInset className="min-w-0">
            <header className="sticky top-0 z-10 flex h-14 shrink-0 items-center gap-2 border-b bg-background/95 px-4 backdrop-blur">
              <SidebarTrigger className="-ml-1" />
              <Separator orientation="vertical" className="mr-2 data-vertical:h-4 data-vertical:self-center" />
              <AppBreadcrumb tenantName={me.tenant.name} title={titleForPath(pathname)} />
              <div className="ml-auto flex shrink-0 items-center gap-1">
                <GlobalSearch />
                <NotificationBell />
                <HeaderUserMenu me={me} />
              </div>
            </header>
            <main className="flex flex-1 flex-col p-4 md:p-6">
              <SubscriptionBanner me={me} />
              {children}
            </main>
          </SidebarInset>
        </SidebarProvider>
      </RealtimeProvider>
    </SessionProvider>
  );
}
