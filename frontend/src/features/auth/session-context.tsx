"use client";

import { createContext, useContext, type ReactNode } from "react";

import type { MeResponse } from "@/types/api";

type Session = {
  me: MeResponse;
  isAdmin: boolean;
};

const SessionContext = createContext<Session | null>(null);

export function SessionProvider({ me, children }: { me: MeResponse; children: ReactNode }) {
  return (
    <SessionContext.Provider value={{ me, isAdmin: me.role === "ADMIN_EMPRESA" }}>
      {children}
    </SessionContext.Provider>
  );
}

/** Usuário autenticado. Disponível em qualquer componente dentro do AppShell. */
export function useSession(): Session {
  const session = useContext(SessionContext);
  if (!session) {
    throw new Error("useSession precisa ser usado dentro do AppShell");
  }
  return session;
}
