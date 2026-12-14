import type { Metadata } from "next";

import { AdminOnly } from "@/components/admin-only";
import { TeamView } from "@/features/team/components/team-view";

export const metadata: Metadata = { title: "Equipe" };

export default function TeamPage() {
  return (
    <AdminOnly>
      <TeamView />
    </AdminOnly>
  );
}
