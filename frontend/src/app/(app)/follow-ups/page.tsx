import type { Metadata } from "next";

import { FollowUpsView } from "@/features/follow-ups/components/follow-ups-view";

export const metadata: Metadata = { title: "Follow-ups" };

export default function FollowUpsPage() {
  return <FollowUpsView />;
}
