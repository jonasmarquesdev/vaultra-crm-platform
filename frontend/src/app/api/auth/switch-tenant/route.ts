import type { NextRequest } from "next/server";

import { changeTenant } from "@/lib/server/backend";

/** Troca a empresa ativa e grava a nova sessão nos cookies. Devolve os dados do usuário na nova empresa. */
export function POST(request: NextRequest) {
  return changeTenant(request, "/api/auth/switch-tenant");
}
