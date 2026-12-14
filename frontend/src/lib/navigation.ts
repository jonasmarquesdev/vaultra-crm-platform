/**
 * Navegação completa (recarrega o documento) para uma rota do próprio app.
 *
 * Usada de propósito após login, cadastro, logout e sessão expirada, em vez de `router.push`:
 * o proxy e o app precisam reler os cookies de sessão do zero, e nada do estado preservado
 * pelo App Router (cache do TanStack Query, `<Activity>`) pode sobreviver à troca de usuário.
 */
export function hardNavigate(path: string): void {
  window.location.assign(new URL(path, window.location.origin));
}
