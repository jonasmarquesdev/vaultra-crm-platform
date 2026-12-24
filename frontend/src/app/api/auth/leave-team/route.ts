import type { NextRequest } from "next/server";

import { changeTenant } from "@/lib/server/backend";

/** A pessoa sai da empresa ativa. Devolve a sessão na próxima empresa dela ou, se não houver outra, 204 sem sessão. */
export function POST(request: NextRequest) {
  return changeTenant(request, "/api/auth/leave-team");
}
