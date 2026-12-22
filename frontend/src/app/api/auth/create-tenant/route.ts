import type { NextRequest } from "next/server";

import { changeTenant } from "@/lib/server/backend";

/** Cria mais uma empresa para quem já tem conta. A sessão passa a ser a da empresa nova. */
export function POST(request: NextRequest) {
  return changeTenant(request, "/api/auth/create-tenant", 201);
}
