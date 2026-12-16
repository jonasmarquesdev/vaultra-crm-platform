import { NextResponse } from "next/server";

import { backendUnavailable, backendUrl } from "@/lib/server/backend";

/** Sugestões de catálogo exibidas na tela de cadastro. Público: repassa sem token. */
export async function GET() {
  try {
    const response = await fetch(backendUrl("/api/auth/catalog-presets"), { cache: "no-store" });
    return new NextResponse(await response.text(), {
      status: response.status,
      headers: { "content-type": response.headers.get("content-type") ?? "application/json" },
    });
  } catch {
    return backendUnavailable();
  }
}
