import type { Metadata } from "next";

import { AdminOnly } from "@/components/admin-only";
import { CompanyDeletionCard } from "@/features/settings/components/company-deletion-card";
import { CompanySettingsForm } from "@/features/settings/components/company-settings-form";

export const metadata: Metadata = { title: "Empresa" };

export default function CompanySettingsPage() {
  return (
    <AdminOnly>
      <CompanySettingsForm />
      <CompanyDeletionCard />
    </AdminOnly>
  );
}
