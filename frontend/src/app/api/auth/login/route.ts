import type { NextRequest } from "next/server";

import { authenticate } from "@/lib/server/backend";

/** Autentica no backend e grava os tokens em cookies httpOnly. Devolve apenas os dados do usuário. */
export function POST(request: NextRequest) {
  return authenticate(request, "/api/auth/login");
}
