import type { Metadata } from "next";

import { AdminOnly } from "@/components/admin-only";
import { CompanySettingsForm } from "@/features/settings/components/company-settings-form";

export const metadata: Metadata = { title: "Empresa" };

export default function CompanySettingsPage() {
  return (
    <AdminOnly>
      <CompanySettingsForm />
    </AdminOnly>
  );
}
