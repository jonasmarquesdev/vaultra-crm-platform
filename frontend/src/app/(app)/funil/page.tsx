import type { Metadata } from "next";

import { PipelineBoard } from "@/features/pipeline/components/pipeline-board";

export const metadata: Metadata = { title: "Funil" };

export default function PipelinePage() {
  return <PipelineBoard />;
}
