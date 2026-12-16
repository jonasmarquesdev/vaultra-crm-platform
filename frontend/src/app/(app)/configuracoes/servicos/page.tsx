import type { Metadata } from "next";

import { AdminOnly } from "@/components/admin-only";
import { CatalogSettings } from "@/features/catalog/components/catalog-settings";

export const metadata: Metadata = { title: "Serviços" };

export default function CatalogSettingsPage() {
  return (
    <AdminOnly>
      <CatalogSettings />
    </AdminOnly>
  );
}
