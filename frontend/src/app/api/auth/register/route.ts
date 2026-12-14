import type { NextRequest } from "next/server";

import { authenticate } from "@/lib/server/backend";

/** Cadastro da empresa + administrador. Já deixa o usuário autenticado. */
export function POST(request: NextRequest) {
  return authenticate(request, "/api/auth/register", 201);
}
