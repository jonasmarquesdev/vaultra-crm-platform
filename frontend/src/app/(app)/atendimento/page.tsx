import type { Metadata } from "next";
import { Suspense } from "react";

import { Skeleton } from "@/components/ui/skeleton";
import { InboxView } from "@/features/inbox/components/inbox-view";

export const metadata: Metadata = { title: "Atendimento" };

export default function InboxPage() {
  return (
    <Suspense fallback={<Skeleton className="h-[calc(100svh-12rem)] w-full rounded-xl" />}>
      <InboxView />
    </Suspense>
  );
}
