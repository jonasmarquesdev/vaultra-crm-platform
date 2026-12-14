import type { ReactNode } from "react";

import { VaultraLogo } from "@/components/brand/vaultra-logo";

export default function AuthLayout({ children }: { children: ReactNode }) {
  return (
    <div className="flex min-h-svh flex-col items-center justify-center gap-8 bg-brand p-6">
      <VaultraLogo tone="negative" className="h-10" />
      <div className="w-full max-w-sm">{children}</div>
    </div>
  );
}
