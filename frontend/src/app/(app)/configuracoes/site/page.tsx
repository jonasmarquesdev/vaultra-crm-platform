import type { Metadata } from "next";

import { AdminOnly } from "@/components/admin-only";
import { SiteFormSettings } from "@/features/settings/components/site-form-settings";

export const metadata: Metadata = { title: "Formulário do site" };

export default function SiteFormSettingsPage() {
  return (
    <AdminOnly>
      <SiteFormSettings />
    </AdminOnly>
  );
}
