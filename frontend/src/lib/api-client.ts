// Cliente HTTP do navegador. Todas as chamadas passam pelo BFF em /api/backend, que injeta o token.

import type { ProblemDetail } from "@/types/api";

export class ApiError extends Error {
  readonly status: number;
  readonly code?: string;
  readonly fieldErrors: Record<string, string>;

  constructor(problem: ProblemDetail) {
    super(problem.detail ?? problem.title ?? "Erro inesperado. Tente novamente.");
    this.name = "ApiError";
    this.status = problem.status;
    this.code = problem.code;
    this.fieldErrors = problem.errors ?? {};
  }

  get isUnauthorized(): boolean {
    return this.status === 401;
  }

  get isSubscriptionInactive(): boolean {
    return this.status === 402;
  }
}

type QueryValue = string | number | boolean | null | undefined;

export type RequestOptions = {
  method?: "GET" | "POST" | "PUT" | "PATCH" | "DELETE";
  body?: unknown;
  query?: Record<string, QueryValue>;
  signal?: AbortSignal;
  /** Termina a chamada mesmo que a página seja fechada. */
  keepalive?: boolean;
};

export function buildQuery(query?: Record<string, QueryValue>): string {
  if (!query) {
    return "";
  }
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(query)) {
    if (value !== undefined && value !== null && value !== "") {
      params.append(key, String(value));
    }
  }
  const search = params.toString();
  return search ? `?${search}` : "";
}

async function toProblem(response: Response): Promise<ProblemDetail> {
  try {
    const data = (await response.json()) as Partial<ProblemDetail>;
    return { ...data, status: response.status };
  } catch {
    return { status: response.status, detail: response.statusText || undefined };
  }
}

/** Faz a requisição e devolve o JSON tipado; lança {@link ApiError} para respostas de erro. */
export async function request<T>(url: string, options: RequestOptions = {}): Promise<T> {
  const response = await fetch(`${url}${buildQuery(options.query)}`, {
    method: options.method ?? "GET",
    headers:
      options.body === undefined
        ? { Accept: "application/json" }
        : { Accept: "application/json", "Content-Type": "application/json" },
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
    cache: "no-store",
    signal: options.signal,
    keepalive: options.keepalive,
  });

  if (!response.ok) {
    throw new ApiError(await toProblem(response));
  }
  if (response.status === 204) {
    return undefined as T;
  }
  const text = await response.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

/** Chamada à API do CRM: {@code api("/leads")} vira {@code GET /api/backend/leads}. */
export function api<T>(path: string, options?: RequestOptions): Promise<T> {
  return request<T>(`/api/backend${path}`, options);
}

export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    return error.message;
  }
  if (error instanceof Error) {
    return error.message;
  }
  return "Erro inesperado. Tente novamente.";
}
