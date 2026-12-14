import { NextResponse, type NextRequest } from "next/server";

import {
  applySessionCookies,
  backendUnavailable,
  backendUrl,
  clearSessionCookies,
  refreshSession,
  type RefreshResult,
} from "@/lib/server/backend";
import { ACCESS_TOKEN_COOKIE, REFRESH_TOKEN_COOKIE } from "@/lib/session-cookies";

/**
 * BFF: repassa /api/backend/<caminho> para <BACKEND_URL>/api/<caminho> com o access token do cookie.
 * Se o token expirou, renova a sessão uma vez e repete a chamada. A resposta é repassada como stream,
 * o que mantém o SSE (/api/backend/realtime/stream) funcionando sem buffer.
 */

type Context = { params: Promise<{ path: string[] }> };

const FORWARDED_REQUEST_HEADERS = ["accept", "content-type", "last-event-id"];
const FORWARDED_RESPONSE_HEADERS = ["content-type", "content-disposition", "location"];

async function forward(
  request: NextRequest,
  target: string,
  body: ArrayBuffer | undefined,
  accessToken: string | undefined,
): Promise<Response> {
  const headers = new Headers();
  for (const name of FORWARDED_REQUEST_HEADERS) {
    const value = request.headers.get(name);
    if (value) {
      headers.set(name, value);
    }
  }
  if (accessToken) {
    headers.set("Authorization", `Bearer ${accessToken}`);
  }
  return fetch(target, {
    method: request.method,
    headers,
    body,
    cache: "no-store",
    redirect: "manual",
    signal: request.signal,
  });
}

async function handler(request: NextRequest, context: Context) {
  const { path } = await context.params;
  const target = backendUrl(`/api/${path.map(encodeURIComponent).join("/")}${request.nextUrl.search}`);
  const body =
    request.method === "GET" || request.method === "HEAD" ? undefined : await request.arrayBuffer();

  let accessToken = request.cookies.get(ACCESS_TOKEN_COOKIE)?.value;
  const refreshToken = request.cookies.get(REFRESH_TOKEN_COOKIE)?.value;
  let refresh: RefreshResult | null = null;

  if (!accessToken && refreshToken) {
    refresh = await refreshSession(refreshToken);
    if (refresh.status === "unavailable") {
      return backendUnavailable();
    }
    accessToken = refresh.status === "renewed" ? refresh.tokens.accessToken : undefined;
  }

  let upstream: Response;
  try {
    upstream = await forward(request, target, body, accessToken);
    if (upstream.status === 401 && refreshToken && refresh === null) {
      refresh = await refreshSession(refreshToken);
      if (refresh.status === "renewed") {
        await upstream.body?.cancel();
        upstream = await forward(request, target, body, refresh.tokens.accessToken);
      } else if (refresh.status === "unavailable") {
        await upstream.body?.cancel();
        return backendUnavailable();
      }
    }
  } catch {
    // Backend inacessível: os cookies ficam como estão.
    return backendUnavailable();
  }

  const headers = new Headers();
  for (const name of FORWARDED_RESPONSE_HEADERS) {
    const value = upstream.headers.get(name);
    if (value) {
      headers.set(name, value);
    }
  }
  const isEventStream = upstream.headers.get("content-type")?.includes("text/event-stream") ?? false;
  // "no-transform" evita que a compressão do servidor bufferize o stream SSE.
  headers.set("Cache-Control", isEventStream ? "no-cache, no-transform" : "no-store");
  if (isEventStream) {
    headers.set("X-Accel-Buffering", "no");
  }

  const hasBody = upstream.status !== 204 && upstream.status !== 304;
  const response = new NextResponse(hasBody ? upstream.body : null, {
    status: upstream.status,
    headers,
  });

  if (refresh?.status === "renewed") {
    applySessionCookies(response, refresh.tokens);
  } else if (refresh?.status === "rejected") {
    // Só encerra a sessão quando o backend recusou o refresh token de fato.
    clearSessionCookies(response);
  }
  return response;
}

export { handler as GET, handler as POST, handler as PUT, handler as PATCH, handler as DELETE };
