// Nomes dos cookies de sessão. Compartilhado entre o proxy (proteção de rotas) e os route handlers.
// Os tokens ficam em cookies httpOnly: o JavaScript do navegador nunca tem acesso a eles.

export const ACCESS_TOKEN_COOKIE = "vaultra_at";
export const REFRESH_TOKEN_COOKIE = "vaultra_rt";
