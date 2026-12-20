import type { Metadata } from "next";
import { Suspense } from "react";

import { Skeleton } from "@/components/ui/skeleton";
import { PipelineBoard } from "@/features/pipeline/components/pipeline-board";

export const metadata: Metadata = { title: "Funil" };

export default function PipelinePage() {
  return (
    <Suspense fallback={<Skeleton className="h-96 w-full rounded-xl" />}>
      <PipelineBoard />
    </Suspense>
  );
}
