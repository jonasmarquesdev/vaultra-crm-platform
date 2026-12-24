"use client";

import { MutationCache, QueryCache, QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { useState, type ReactNode } from "react";
import { toast } from "sonner";

import { Toaster } from "@/components/ui/sonner";
import { TooltipProvider } from "@/components/ui/tooltip";
import { ApiError } from "@/lib/api-client";
import { hardNavigate } from "@/lib/navigation";

const SUBSCRIPTION_PAGE = "/configuracoes/assinatura";
/** Funcionam sem assinatura ativa. Na da empresa, quem cancelou pode excluí-la. */
const PAGES_WITHOUT_SUBSCRIPTION = [SUBSCRIPTION_PAGE, "/configuracoes/empresa"];

/**
 * Tratamento global de erros da API:
 * - 401: sessão expirada/inválida → recarrega em /login (limpa todo o estado do cliente);
 * - 402: assinatura inativa → leva à tela de assinatura, a não ser nas que funcionam sem ela.
 */
function handleGlobalError(error: unknown) {
  if (!(error instanceof ApiError) || typeof window === "undefined") {
    return;
  }
  if (error.isUnauthorized) {
    const next = encodeURIComponent(window.location.pathname + window.location.search);
    hardNavigate(`/login?next=${next}`);
    return;
  }
  const { pathname } = window.location;
  if (error.isSubscriptionInactive && !PAGES_WITHOUT_SUBSCRIPTION.some((page) => pathname.startsWith(page))) {
    toast.warning("A assinatura da empresa não está ativa.", { id: "subscription-inactive" });
    hardNavigate(SUBSCRIPTION_PAGE);
  }
}

function createQueryClient() {
  return new QueryClient({
    queryCache: new QueryCache({ onError: handleGlobalError }),
    mutationCache: new MutationCache({ onError: handleGlobalError }),
    defaultOptions: {
      queries: {
        staleTime: 30_000,
        refetchOnWindowFocus: false,
        retry: (failureCount, error) =>
          !(error instanceof ApiError && error.status < 500) && failureCount < 2,
      },
    },
  });
}

export function Providers({ children }: { children: ReactNode }) {
  const [queryClient] = useState(createQueryClient);

  return (
    <QueryClientProvider client={queryClient}>
      <TooltipProvider delayDuration={200}>
        {children}
        {/* Abaixo do cabeçalho (h-14), para não cobrir a busca e o sino. */}
        <Toaster richColors position="top-right" offset={{ top: 64 }} mobileOffset={{ top: 64 }} />
      </TooltipProvider>
    </QueryClientProvider>
  );
}
