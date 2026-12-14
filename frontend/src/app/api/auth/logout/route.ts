import { NextResponse, type NextRequest } from "next/server";

import { clearSessionCookies, postToBackend } from "@/lib/server/backend";
import { REFRESH_TOKEN_COOKIE } from "@/lib/session-cookies";

/** Revoga o refresh token no backend (melhor esforço) e remove os cookies de sessão. */
export async function POST(request: NextRequest) {
  const refreshToken = request.cookies.get(REFRESH_TOKEN_COOKIE)?.value;
  if (refreshToken) {
    await postToBackend("/api/auth/logout", { refreshToken }).catch(() => undefined);
  }
  const response = new NextResponse(null, { status: 204 });
  clearSessionCookies(response);
  return response;
}
