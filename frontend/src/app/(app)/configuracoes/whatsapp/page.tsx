import type { Metadata } from "next";

import { AdminOnly } from "@/components/admin-only";
import { WhatsAppSettingsForm } from "@/features/settings/components/whatsapp-settings-form";

export const metadata: Metadata = { title: "WhatsApp" };

export default function WhatsAppSettingsPage() {
  return (
    <AdminOnly>
      <WhatsAppSettingsForm />
    </AdminOnly>
  );
}
