// Utilitários exclusivos do servidor (route handlers): acesso ao backend e gestão dos cookies de sessão.

import { NextResponse, type NextRequest } from "next/server";

import { ACCESS_TOKEN_COOKIE, REFRESH_TOKEN_COOKIE } from "@/lib/session-cookies";
import type { ProblemDetail, TokenResponse } from "@/types/api";

const DEFAULT_BACKEND_URL = "http://localhost:8080";

export function backendUrl(path: string): string {
  const base = (process.env.BACKEND_URL ?? DEFAULT_BACKEND_URL).replace(/\/+$/, "");
  return `${base}${path}`;
}

const secure = process.env.NODE_ENV === "production";

export function applySessionCookies(response: NextResponse, tokens: TokenResponse): void {
  response.cookies.set(ACCESS_TOKEN_COOKIE, tokens.accessToken, {
    httpOnly: true,
    sameSite: "lax",
    secure,
    path: "/",
    expires: new Date(tokens.accessTokenExpiresAt),
  });
  response.cookies.set(REFRESH_TOKEN_COOKIE, tokens.refreshToken, {
    httpOnly: true,
    sameSite: "lax",
    secure,
    path: "/",
    expires: new Date(tokens.refreshTokenExpiresAt),
  });
}

export function clearSessionCookies(response: NextResponse): void {
  response.cookies.delete(ACCESS_TOKEN_COOKIE);
  response.cookies.delete(REFRESH_TOKEN_COOKIE);
}

export function problem(status: number, code: string, detail: string): NextResponse {
  const body: ProblemDetail = { status, code, detail };
  return NextResponse.json(body, { status, headers: { "Content-Type": "application/problem+json" } });
}

export function backendUnavailable(): NextResponse {
  return problem(502, "BACKEND_UNAVAILABLE", "Não foi possível conectar à API do CRM.");
}

/** Chama um endpoint de autenticação do backend com corpo JSON. Rejeita se o backend estiver inacessível. */
export async function postToBackend(path: string, body: unknown): Promise<Response> {
  return fetch(backendUrl(path), {
    method: "POST",
    headers: { "Content-Type": "application/json", Accept: "application/json" },
    body: JSON.stringify(body),
    cache: "no-store",
  });
}

/**
 * Login e cadastro: repassa o corpo ao backend, grava os tokens em cookies httpOnly e devolve ao navegador
 * apenas os dados do usuário. Erros do backend (ProblemDetail) são repassados como vieram.
 */
export async function authenticate(request: NextRequest, path: string, successStatus = 200): Promise<NextResponse> {
  let payload: unknown;
  try {
    payload = await request.json();
  } catch {
    return problem(400, "MALFORMED_REQUEST", "Corpo da requisição inválido.");
  }

  try {
    return await startSession(await postToBackend(path, payload), successStatus);
  } catch {
    return backendUnavailable();
  }
}

/** Grava nos cookies a sessão devolvida pelo backend, ou repassa o erro dele. Um 204 quer dizer que ela acabou. */
async function startSession(upstream: Response, successStatus = 200): Promise<NextResponse> {
  if (!upstream.ok) {
    return new NextResponse(upstream.body, {
      status: upstream.status,
      headers: { "Content-Type": upstream.headers.get("Content-Type") ?? "application/problem+json" },
    });
  }

  if (upstream.status === 204) {
    const response = new NextResponse(null, { status: 204 });
    clearSessionCookies(response);
    return response;
  }

  const tokens = (await upstream.json()) as TokenResponse;
  const response = NextResponse.json(tokens.user, { status: successStatus });
  applySessionCookies(response, tokens);
  return response;
}

/**
 * - renewed: novos tokens;
 * - rejected: o backend recusou o refresh token (expirado, revogado, já usado) → a sessão acabou;
 * - unavailable: backend fora do ar ou com erro 5xx → a sessão continua válida, só não deu para renovar agora.
 */
export type RefreshResult =
  | { status: "renewed"; tokens: TokenResponse }
  | { status: "rejected" }
  | { status: "unavailable" };

type InFlightRefresh = { promise: Promise<RefreshResult>; settledAt?: number };

/**
 * O backend rotaciona o refresh token a cada uso. Várias requisições paralelas do mesmo navegador podem
 * encontrar o access token expirado ao mesmo tempo; esta tabela garante uma única chamada de refresh por
 * token e reaproveita o resultado por alguns segundos para as requisições que chegarem logo depois.
 * Falhas de disponibilidade não são reaproveitadas: a próxima requisição tenta de novo.
 */
const refreshes = new Map<string, InFlightRefresh>();
const REUSE_WINDOW_MS = 15_000;

async function callRefresh(refreshToken: string): Promise<RefreshResult> {
  try {
    const response = await postToBackend("/api/auth/refresh", { refreshToken });
    if (response.ok) {
      return { status: "renewed", tokens: (await response.json()) as TokenResponse };
    }
    return response.status >= 500 ? { status: "unavailable" } : { status: "rejected" };
  } catch {
    return { status: "unavailable" };
  }
}

export function refreshSession(refreshToken: string): Promise<RefreshResult> {
  const now = Date.now();
  for (const [token, entry] of refreshes) {
    if (entry.settledAt !== undefined && now - entry.settledAt > REUSE_WINDOW_MS) {
      refreshes.delete(token);
    }
  }

  const existing = refreshes.get(refreshToken);
  if (existing) {
    return existing.promise;
  }

  const entry: InFlightRefresh = {
    promise: callRefresh(refreshToken).then((result) => {
      if (result.status === "unavailable") {
        refreshes.delete(refreshToken);
      } else {
        entry.settledAt = Date.now();
      }
      return result;
    }),
  };
  refreshes.set(refreshToken, entry);
  return entry.promise;
}

/**
 * Muda a empresa ativa: para uma que já existe, para uma recém-criada ou ao sair da atual. Repassa o corpo com o refresh
 * token do cookie; o backend devolve uma sessão nova, que substitui a atual, e a anterior deixa de valer. Um pedido
 * recusado mantém a sessão como está.
 */
export async function changeTenant(request: NextRequest, path: string, successStatus = 200): Promise<NextResponse> {
  const payload: unknown = await request.json().catch(() => null);
  if (typeof payload !== "object" || payload === null) {
    return problem(400, "MALFORMED_REQUEST", "Corpo da requisição inválido.");
  }
  const attempt = (refreshToken: string) => postToBackend(path, { ...payload, refreshToken });

  const refreshToken = request.cookies.get(REFRESH_TOKEN_COOKIE)?.value;
  if (!refreshToken) {
    return problem(401, "INVALID_REFRESH_TOKEN", "Sessão expirada. Faça login novamente.");
  }
  try {
    let upstream = await attempt(refreshToken);
    if (upstream.status === 401) {
      // Outra requisição pode ter renovado a sessão neste instante: nesse caso vale o token que ela recebeu.
      const refresh = await refreshSession(refreshToken);
      if (refresh.status === "unavailable") {
        return backendUnavailable();
      }
      if (refresh.status === "rejected") {
        const response = await startSession(upstream);
        clearSessionCookies(response);
        return response;
      }
      upstream = await attempt(refresh.tokens.refreshToken);
    }
    return await startSession(upstream, successStatus);
  } catch {
    return backendUnavailable();
  }
}
