# Vaultra CRM — Frontend

Interface web do Vaultra CRM em Next.js 16 (App Router, TypeScript, Tailwind CSS 4 e shadcn/ui). Consome a API Spring Boot em `../backend`.

## Requisitos

- Node.js 20.9 ou superior
- Backend rodando (por padrão em `http://localhost:8080`)

## Configuração

```bash
cp .env.example .env.local   # ajuste BACKEND_URL se necessário
npm install
npm run dev                  # http://localhost:3000
```

| Variável      | Padrão                  | Descrição                                                                 |
| ------------- | ----------------------- | ------------------------------------------------------------------------- |
| `BACKEND_URL` | `http://localhost:8080` | URL base da API. É lida só no servidor Next.js e nunca chega ao navegador. |

## Scripts

| Comando         | O que faz                         |
| --------------- | --------------------------------- |
| `npm run dev`   | Servidor de desenvolvimento       |
| `npm run build` | Build de produção                 |
| `npm run start` | Sobe o build de produção          |
| `npm run lint`  | ESLint (`eslint-config-next`)     |

## Arquitetura (BFF)

O navegador nunca recebe os tokens JWT. O servidor Next.js atua como _backend for frontend_:

- `POST /api/auth/login`, `/api/auth/register`, `/api/auth/switch-tenant` (troca de empresa), `/api/auth/create-tenant` (outra empresa com a mesma conta, só para administradores), `/api/auth/leave-team` (sair da empresa) e `/api/auth/logout` chamam a API e gravam ou apagam os cookies `vaultra_at` (access token) e `vaultra_rt` (refresh token). Os cookies são `httpOnly`, `SameSite=Lax` e `Secure` em produção.
- `/api/backend/[...path]` é um proxy genérico para `${BACKEND_URL}/api/...`. Ele:
  - injeta o `Authorization: Bearer` a partir do cookie;
  - em caso de 401, renova a sessão uma única vez (com deduplicação de renovações concorrentes) e repete a chamada;
  - repassa a resposta em streaming, o que mantém o SSE de `/realtime/stream` funcionando.
- `src/proxy.ts` (antigo `middleware.ts`) redireciona para `/login` quem não tem sessão e manda para `/dashboard` quem já está logado e abre `/login` ou `/cadastro`.
- No cliente, o TanStack Query trata os erros de forma global:
  - 401 leva para `/login`;
  - 402 (`SUBSCRIPTION_INACTIVE`) leva para `/configuracoes/assinatura`, menos em `/configuracoes/empresa`, que funciona sem assinatura.

## Estrutura

```
src/
├── app/
│   ├── (auth)/              # /login, /cadastro
│   ├── (app)/               # páginas autenticadas (layout com sidebar)
│   │   ├── dashboard/  leads/  funil/  follow-ups/  atendimento/  equipe/
│   │   └── configuracoes/   # assinatura/, whatsapp/
│   └── api/                 # route handlers do BFF (auth/*, backend/[...path])
├── components/              # componentes compartilhados; ui/ = shadcn/ui
├── features/<módulo>/       # api.ts (queries/mutations), schemas.ts (Zod), components/
├── hooks/
├── lib/                     # cliente HTTP, formatação pt-BR, rótulos; server/ = só servidor
├── types/api.ts             # contrato da API
└── proxy.ts                 # proteção de rotas
```

## Bibliotecas

| Uso                      | Biblioteca                            |
| ------------------------ | ------------------------------------- |
| Componentes base         | shadcn/ui (Radix)                     |
| Listagem de leads        | TanStack Table                        |
| Funil Kanban             | @dnd-kit                              |
| Gráficos do dashboard    | Recharts                              |
| Formulários e validação  | React Hook Form + Zod                 |
| Notificações             | Sonner                                |
| Cache e requisições      | TanStack Query                        |

Textos, valores (BRL) e datas seguem o padrão pt-BR, com fuso `America/Sao_Paulo`.
