import type { Metadata } from "next";
import { Suspense } from "react";

import { Skeleton } from "@/components/ui/skeleton";
import { SubscriptionView } from "@/features/billing/components/subscription-view";

export const metadata: Metadata = { title: "Assinatura" };

/** Acessível a todos os perfis (o bloqueio por assinatura redireciona para cá); ações só para o admin. */
export default function SubscriptionPage() {
  return (
    <Suspense fallback={<Skeleton className="h-56 w-full max-w-2xl rounded-xl" />}>
      <SubscriptionView />
    </Suspense>
  );
}
