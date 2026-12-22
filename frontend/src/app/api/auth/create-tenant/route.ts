import type { NextRequest } from "next/server";

import { changeTenant } from "@/lib/server/backend";

/** O administrador cria mais uma empresa com a mesma conta. A sessão passa a ser a da empresa nova. */
export function POST(request: NextRequest) {
  return changeTenant(request, "/api/auth/create-tenant", 201);
}
