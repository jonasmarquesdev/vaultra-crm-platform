---
sidebar_label: Arquitetura
sidebar_position: 1
description: Visão geral técnica, multi-tenancy e RLS, autenticação, integrações, modelo de dados e operação no NeonDB.
---

# Arquitetura — Vaultra CRM

As versões e o papel de cada biblioteca estão em [Tecnologias](./tecnologias.md).

## 1. Visão geral

```mermaid
flowchart LR
    subgraph Navegador
        UI[Next.js - React]
    end
    subgraph Web["Next.js (servidor)"]
        BFF["Route Handlers / BFF<br/>cookies httpOnly"]
    end
    subgraph API["Spring Boot API"]
        SEC[Spring Security<br/>JWT + RBAC + bloqueio por assinatura]
        MOD[Módulos: auth, team, leads, pipeline,<br/>deals, follow-ups, conversations, dashboard, billing]
        SSE[RealtimeHub - SSE]
    end
    DB[(PostgreSQL<br/>NeonDB)]
    STRIPE[Stripe]
    META[WhatsApp Cloud API]

    UI -- fetch /api/... --> BFF
    BFF -- Bearer JWT --> SEC --> MOD
    MOD --> DB
    MOD -- Checkout / Portal --> STRIPE
    STRIPE -- webhooks assinados --> API
    MOD -- envio de mensagens --> META
    META -- webhooks assinados --> API
    SSE -- eventos em tempo real --> BFF --> UI
```

- **Backend**: monólito modular. Cada pacote em `com.vaultra.crm` é uma funcionalidade com entidade,
  repositório, serviço, controller e DTOs. É simples de operar no MVP e pode ser dividido depois, se precisar.
- **Frontend**: o Next.js também funciona como BFF (*backend for frontend*). O navegador nunca vê os tokens:
  eles ficam em cookies httpOnly, e um proxy (`/api/backend/*`) repassa as chamadas para a API com o
  `Authorization: Bearer`.
- **Tempo real**: SSE (Server-Sent Events), e não WebSocket. O fluxo é unidirecional (servidor → cliente),
  atravessa proxies HTTP comuns e reconecta sozinho. Os envios continuam por REST. Cada aba abre **uma** conexão,
  no `RealtimeProvider`, e as telas assinam os eventos dela. Em HTTP/1.1 o navegador aceita 6 conexões por domínio
  somando as abas, então a partir da sexta aba as outras chamadas ficam presas; em produção, sirva a web por HTTP/2.
  A aba fecha a conexão ao sair da página (`pagehide`) e reabre se ela voltar da memória do navegador (`pageshow`). Sem
  isso, cada página guardada para o botão Voltar seguraria uma das 6 conexões.
  Um evento vai para a empresa inteira ou só para uma pessoa (`RealtimeEvent.toUser`), como nas
  [notificações](../regras-de-negocio/notificacoes.md). O que chega à empresa inteira não leva dado que alguém dela não
  possa ver: `lead.updated`, `interaction.updated` e `follow-up.updated` levam só ids, e a tela busca o resto na API,
  que aplica a visibilidade de cada perfil.
- **Presença na conversa**: como o SSE só vai do servidor para o cliente, a aba avisa por REST
  (`PUT /api/conversations/{id}/presence`) ao abrir a conversa, a cada 20 s enquanto está visível e ao começar ou parar
  de digitar. A lista fica em memória (`PresenceBoard`), e a aba que passa 50 s sem avisar sai dela: é o que cobre
  navegador fechado à força e queda de rede. O evento `conversation.presence` vai só para quem está na mesma conversa. A
  mesma lista chega pela resposta do REST e pelo SSE, sem ordem garantida, então leva uma `version` crescente e a tela
  fica com a maior. O banco só é consultado quando a aba abre a conversa, e não a cada aviso.

## 2. Multi-tenancy

Modelo **banco compartilhado, schema compartilhado, coluna `tenant_id`**.

| Decisão | Motivo |
|---|---|
| `tenant_id` em toda tabela de negócio, sempre o primeiro campo dos índices compostos | Isola as consultas e mantém os índices eficientes por empresa |
| `tenant_id` vem **do JWT** (`AuthenticatedUser`) e nunca do corpo ou da URL | O cliente não consegue trocar de empresa manipulando a requisição. As exceções são as rotas que emitem outro JWT: `POST /api/auth/switch-tenant` recebe a empresa de destino e confere o vínculo antes, `POST /api/auth/create-tenant` cria a empresa na hora e `POST /api/auth/leave-team` escolhe a próxima entre os vínculos da pessoa |
| A pessoa (`users`) não tem empresa; o vínculo (`memberships`) tem | A mesma conta participa de várias empresas, com perfil e situação em cada uma |
| Repositórios expõem `findByIdAndTenantId` e Specifications com o tenant | Um id de outra empresa retorna 404, igual a um id inexistente |
| Webhooks descobrem o tenant por um identificador externo (`stripe_customer_id`, `phone_number_id`) | Chamadas sem usuário autenticado também ficam isoladas |

Filtros automáticos do Hibernate (`@TenantId`/`@Filter`) foram dispensados de propósito. O filtro explícito
deixa claro em cada consulta de onde vem o tenant e funciona igual em JPA, JPQL e SQL nativo (dashboard).

### Segunda camada: Row-Level Security (RLS) no PostgreSQL

Se uma consulta esquecer o filtro por `tenant_id`, o próprio banco esconde e recusa as linhas de outra empresa.
Fonte: [`V5__isolamento_por_empresa_com_rls.sql`](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V5__isolamento_por_empresa_com_rls.sql)
e, para pessoas e vínculos, [`V8__vinculos_entre_pessoa_e_empresa.sql`](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V8__vinculos_entre_pessoa_e_empresa.sql).

| Peça | Como funciona |
|---|---|
| Políticas | Toda tabela com `tenant_id` (e `tenants`, pelo `id`) tem RLS e a política `tenant_isolation`: `USING` filtra leituras, atualizações e exclusões; `WITH CHECK` recusa gravar linha de outra empresa. `stripe_events` não tem empresa e fica fora |
| Pessoas | `users` não tem `tenant_id`, e as políticas usam o vínculo: a empresa lê só quem está ou esteve na equipe dela e pode criar contas. Não há política de `UPDATE` nem de `DELETE`, porque nome, e-mail e senha valem em todas as empresas |
| Papéis | A API conecta como `vaultra_app` (só DML, sem `BYPASSRLS`, não é dono das tabelas). As migrations rodam com o dono (`FLYWAY_USERNAME`), que não é afetado pelas políticas |
| Empresa da transação | `TenantTransactionManager` executa `set_config('app.tenant_id', <tenant do JWT>, true)` logo após o `BEGIN`. O valor é local à transação: some no commit e funciona com o PgBouncer do Neon em modo transação |
| Sem empresa | As tabelas aparecem vazias e não aceitam gravação (falha fechada). Toda consulta precisa estar numa transação; os métodos `find...` declarados nos repositórios não abrem uma sozinhos |
| Fluxos sem JWT | Login, refresh, troca de empresa, logout e webhooks descobrem a empresa com o `TenantLookup` (funções `SECURITY DEFINER` que devolvem só o `tenant_id`) e chamam `TenantScope.bind`. Uma transação pertence a uma única empresa; cada número do webhook do WhatsApp é processado na própria transação |
| Consultas entre empresas | Só funções `SECURITY DEFINER` (V8, V10, V11 e V12), com o mínimo na resposta: se um e-mail já tem conta, em quais empresas a pessoa está ativa (a lista do seletor), o encerramento das sessões dela em todas, a conta que ficou sem empresa, quantas empresas aguardam ativação e quais passaram do prazo de exclusão. A API as chama pelo `AccountDirectory`, pelo `RefreshTokenRepository` e pelo `TenantDeletionService` |
| Troca de empresa | São duas transações (`TenantSwitchService`), uma por empresa: a primeira confere o vínculo e revoga o refresh token atual; a segunda grava o novo na empresa de destino. Criar outra empresa segue o mesmo caminho, e a segunda transação é a da empresa nova. Sair de uma empresa também: a primeira desativa o vínculo, e a segunda abre a sessão na próxima, se houver. Se a segunda falhar, a pessoa fica sem sessão e entra de novo, e nenhuma empresa é criada pela metade |
| Exclusão de empresa | `tenants.archived_at` marca a empresa excluída. A tarefa diária das 03:40 (`TenantDeletionService.purgeExpired`) apaga as que passaram de 30 dias, uma transação por empresa, com o RLS valendo. As tabelas não apagam em cascata a partir de `tenants`: a ordem está na lista `TABLES`, e uma tabela nova com `tenant_id` precisa entrar nela |
| Verificação na subida | `RowLevelSecurityConfig` interrompe a inicialização se o usuário do banco ignorar o RLS (superusuário, `BYPASSRLS` ou dono das tabelas) |
| Testes | `RowLevelSecurityIT` confere que toda tabela com `tenant_id` tem RLS e política, e que consultas sem filtro só enxergam a empresa da transação. `MembershipIT` e `RealtimeIT` cobrem a pessoa em duas empresas |

Ao criar uma tabela com `tenant_id`, inclua na mesma migration o `enable row level security` e a política
`tenant_isolation`. As permissões do `vaultra_app` já vêm por `alter default privileges`.

O RLS protege contra erros de lógica na aplicação. Ele não protege contra SQL injection, que poderia trocar o
`app.tenant_id`. Contra isso continuam valendo as consultas parametrizadas.

## 3. Autenticação e perfis (RBAC)

- **Login** com e-mail e senha (BCrypt). O e-mail é único na plataforma, então o login não pede a empresa: abre a
  última usada entre os vínculos ativos (`memberships.last_login_at`).
- **Access token** JWT HS256 de 15 min com os claims `sub` (usuário), `tenant_id` (empresa ativa) e `role` (perfil do
  vínculo com ela).
- **Refresh token** opaco de 30 dias. O banco guarda só o hash SHA-256. A cada uso, o token é revogado e outro
  é emitido (rotação). Se um token revogado for reapresentado depois da janela de tolerância de 30 s, todas
  as sessões do usuário são encerradas, em todas as empresas (indício de vazamento).
- **Troca de empresa**: `POST /api/auth/switch-tenant` recebe o refresh token e a empresa de destino, revoga o token e
  emite um par novo, com o perfil do vínculo com ela. O JWT anterior continua válido até vencer, mas só para a
  empresa anterior. Empresa inexistente e empresa sem vínculo ativo recebem a mesma resposta: 404
  (`TENANT_UNAVAILABLE`), e a sessão atual continua.
- **Criação de outra empresa**: `POST /api/auth/create-tenant` recebe o refresh token, o nome e o catálogo inicial.
  Exige vínculo ativo com a empresa atual e o perfil `ADMIN_EMPRESA` nela, conferido no banco (403 para os outros
  perfis, sem encerrar a sessão), e devolve tokens da empresa nova. Com o bloqueio por assinatura ligado, recusa a
  segunda empresa aguardando ativação da mesma pessoa (409, `PENDING_TENANT`). Fica fora do bloqueio por assinatura,
  como todo o `/api/auth`.
- **Saída de uma empresa**: `POST /api/auth/leave-team` recebe o refresh token e desativa o vínculo com a empresa
  dele. Devolve tokens da próxima empresa da pessoa ou **204**, sem sessão, e o BFF apaga os cookies. O único
  administrador ativo recebe 409 (`LAST_ADMIN`); a conferência bloqueia as linhas dos administradores, para que dois não
  saiam ao mesmo tempo.
- **Exclusão de empresa**: `POST /api/settings/company/deletion` arquiva a empresa e `DELETE` na mesma rota a restaura.
  O perfil é conferido no banco, e não só no JWT. Login, troca e refresh de uma empresa arquivada só funcionam para os
  administradores dela.
- **Cadastro com conta existente**: `POST /api/auth/register` aceita o e-mail de quem não está ativo em nenhuma empresa,
  se a senha for a da conta. Nos outros casos, responde `EMAIL_IN_USE` sempre com o mesmo texto.
- **Rotas de sessão** (login, cadastro, refresh, troca, criação e saída de empresa e logout) ignoram o `Authorization`: a
  empresa vem do refresh token, do e-mail ou é criada ali, e não de um JWT que o cliente ainda esteja enviando.
- **Outras abas**: os cookies valem para o navegador inteiro. Login, cadastro, troca, criação e saída avisam as outras abas por
  `BroadcastChannel`, e elas recarregam no Dashboard da empresa nova. A recarga descarta o cache e reabre o SSE.
- **Assinatura**: o `SubscriptionAccessFilter` responde **402** (`SUBSCRIPTION_INACTIVE`) quando a assinatura
  está em `INCOMPLETE` ou `CANCELED`. Continuam liberados `/api/auth`, `/api/billing`, `/api/settings/company` e os
  webhooks, para que a empresa consiga regularizar ou ser excluída. `PAST_DUE` mantém o acesso enquanto o Stripe tenta cobrar de novo.

| Recurso | ADMIN_EMPRESA | VENDEDOR / ATENDENTE |
|---|---|---|
| Leads | todos | os próprios + os sem responsável (fila vinda do WhatsApp) |
| Oportunidades (funil) | todas, com filtro por responsável | as próprias |
| Follow-ups | todos | os atribuídos a si |
| Conversas (WhatsApp) | inbox compartilhada da empresa | inbox compartilhada da empresa |
| Dashboard | empresa inteira + desempenho por membro | só os próprios números |
| Ver o status da assinatura | sim | sim |
| Equipe, contratar ou alterar a assinatura, dados da empresa, excluir e restaurar a empresa, config. WhatsApp, criar outra empresa | sim | não (403) |
| Sair da empresa | sim, se não for o único administrador ativo | sim |

Regras completas de cada perfil, da sessão e da gestão da equipe:
[Equipe, perfis e acesso](../regras-de-negocio/equipe-perfis-e-acesso.md).

## 4. Cobrança (Stripe)

Plano **por assento**: o preço (`STRIPE_PRICE_ID`) é recorrente e a quantidade é o número de usuários. Esta seção
trata da integração; o que cada status permite e o bloqueio estão em
[Assinatura e cobrança](../regras-de-negocio/assinatura-e-cobranca.md).

```mermaid
sequenceDiagram
    participant A as Admin
    participant API
    participant S as Stripe
    A->>API: POST /api/billing/checkout
    API->>S: cria Customer (1x) + Checkout Session (client_reference_id = tenant)
    API-->>A: url do Checkout
    A->>S: paga
    S->>API: checkout.session.completed
    API->>S: busca a Subscription
    API->>API: tenant ACTIVE, seat_limit = quantidade
    S->>API: invoice.payment_failed → PAST_DUE / invoice.paid → ACTIVE
    S->>API: customer.subscription.updated|deleted → status e assentos
```

- Webhooks: assinatura `Stripe-Signature` validada e idempotência pela tabela `stripe_events`.
- O Stripe não garante a ordem dos eventos. Status, assentos e fim do período vêm sempre do objeto
  `Subscription`; os eventos de fatura só fazem as transições seguras (ACTIVE ⇄ PAST_DUE).
- O **limite de assentos** vale ao criar ou reativar usuários (`SEAT_LIMIT_REACHED`). Mais assentos são
  contratados pelo Customer Portal.

**Alternativas avaliadas**: Mercado Pago e Asaas têm Pix e boleto nativos e taxas menores para o mercado
brasileiro. O Asaas é bem simples para cobrança recorrente de PJ. O Stripe foi mantido como base porque tem
Checkout e Portal prontos, webhooks maduros e assinatura por assento nativa. Como a integração está isolada em
`StripeGateway` e `StripeWebhookService`, dá para incluir um segundo provedor depois sem mexer no domínio.

## 5. WhatsApp Business (Cloud API)

Esta seção trata da integração; as regras do atendimento estão em
[Atendimento pelo WhatsApp](../regras-de-negocio/atendimento-whatsapp.md).

- Um único app da Meta e um único webhook (`/api/webhooks/whatsapp`) atendem todas as empresas. A empresa é
  identificada pelo `phone_number_id` da tabela `whatsapp_channels`.
- Cada empresa cadastra o próprio número e token em **Configurações > WhatsApp**. O token é guardado com
  **AES-256-GCM** (`SecretCipher`, chave em `APP_ENCRYPTION_KEY`) e nunca é devolvido pela API.
- Recebimento: o HMAC `X-Hub-Signature-256` é validado; a mensagem é idempotente pelo `wamid`; a conversa
  (uma por contato) é criada; o contato é vinculado a um lead pelo telefone ou vira um lead novo com origem
  `WHATSAPP` e sem responsável.
- Toda alteração de uma conversa (mensagem recebida, envio, leitura, responsável, encerrar e reabrir) bloqueia a linha
  dela no banco até o fim da transação. Mensagens que chegam juntas contam todas como não lidas, e a que chega no
  instante em que alguém encerra reabre a conversa.
- Envio: `WhatsAppGateway` (porta) → `WhatsAppCloudApiGateway` (implementação). A mensagem é gravada como
  `PENDING`, enviada fora da transação e marcada como `SENT` ou `FAILED`. Os status `delivered` e `read`
  chegam pelo webhook e nunca fazem o status regredir.
- **Janela de 24 h**: texto livre só é aceito até 24 h após a última mensagem do cliente. Fora dela a API
  responde `OUTSIDE_SERVICE_WINDOW`, e é preciso enviar um template aprovado.
- **Atenção (Brasil)**: o `wa_id` de celulares brasileiros pode vir **sem o nono dígito**. O vínculo com o lead
  é feito por igualdade exata, então o próximo passo é tratar as duas variantes.

## 6. Modelo de dados

```mermaid
erDiagram
    tenants ||--o{ memberships : equipe
    users ||--o{ memberships : participa
    tenants ||--o{ pipeline_stages : configura
    tenants ||--o{ leads : possui
    tenants ||--o| whatsapp_channels : vincula
    users ||--o{ refresh_tokens : sessoes
    users |o--o{ leads : responsavel
    leads ||--o{ deals : origina
    pipeline_stages ||--o{ deals : contem
    users |o--o{ deals : responsavel
    users ||--o{ follow_ups : executa
    leads |o--o{ follow_ups : referencia
    deals |o--o{ follow_ups : referencia
    whatsapp_channels |o--o{ conversations : recebe
    leads |o--o{ conversations : contato
    users |o--o{ conversations : responsavel
    conversations ||--o{ messages : historico
    users |o--o{ messages : enviou
    users ||--o{ notifications : recebe
```

| Tabela | Campos principais |
|---|---|
| `tenants` | name, city, state (UF), timezone, subscription_status, seat_limit, stripe_customer_id, stripe_subscription_id, current_period_end, archived_at (exclusão, com 30 dias para restaurar) |
| `users` | name, email (único global), password_hash |
| `memberships` | tenant_id, user_id (únicos em conjunto), role, job_title (cargo, só informativo), active, last_login_at |
| `refresh_tokens` | tenant_id, user_id, token_hash, expires_at, revoked_at |
| `pipeline_stages` | tenant_id, name, position, type (`OPEN`/`WON`/`LOST`) |
| `leads` | tenant_id, owner_id, name, phone (somente dígitos), email, occupation, city e state (UF, sempre juntos), source, status, notes |
| `deals` | tenant_id, lead_id, stage_id, owner_id, title, value, expected_close_date, closed_at |
| `follow_ups` | tenant_id, assignee_id, lead_id, deal_id, title, description, due_at, status, completed_at, reminded_due_at (prazo já avisado) |
| `whatsapp_channels` | tenant_id (único), phone_number_id (único), access_token_encrypted, active |
| `conversations` | tenant_id, channel_id, lead_id, assignee_id, contact_wa_id (único por tenant), status, last_message_at, last_inbound_at, unread_count |
| `messages` | tenant_id, conversation_id, direction, type, body, external_id (`wamid`, único), status, sent_by_id, occurred_at |
| `notifications` | tenant_id, recipient_id, type, subject, detail, amount, lead_id, deal_id, follow_up_id, conversation_id, occurred_at, read_at |
| `stripe_events` | id do evento (PK), type, processed_at |

O **último contato** com o lead não é coluna: a função `app_lead_last_contact`
([V17](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V17__ultimo_contato_do_lead.sql))
o calcula a partir de interações, conversas e negócios ganhos. Leads e Clientes usam a mesma função, que roda com as
permissões de quem chama, então o RLS continua valendo. Ordenar a lista de leads por ele calcula a função para cada lead
que passa nos filtros: cerca de 35 µs por lead na máquina de desenvolvimento, ou 0,7 s com 20 mil. Acima disso, vale
guardar a data no lead.

Fonte da verdade: [`V1__schema_inicial.sql`](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V1__schema_inicial.sql).
Toda alteração de schema entra como uma nova migration (`V2__...`). O Hibernate roda com `ddl-auto: validate`.

## 7. Estrutura de pastas

```
backend/src/main/java/com/vaultra/crm/
├── auth/          cadastro da empresa, login, refresh token, troca e saída de empresa, /me
├── billing/       Stripe: checkout, portal, webhooks
├── common/        entidades base, erros (ProblemDetail), paginação, utilitários
├── config/        AppProperties (app.*), configuração MVC
├── dashboard/     indicadores agregados (SQL via JdbcClient)
├── deal/          oportunidades e movimentação no funil
├── followup/      tarefas e lembretes (hoje/atrasados/próximos)
├── lead/          CRUD e busca de leads
├── messaging/     conversas e mensagens
│   ├── presence/  quem está com a conversa aberta e quem está digitando (em memória)
│   └── whatsapp/  canal por empresa, gateway da Cloud API, webhook, assinatura HMAC
├── navigation/    contadores do menu (follow-ups atrasados, conversas não lidas)
├── notification/  sino: destinatários, leitura e limpeza após 90 dias
├── pipeline/      etapas do funil
├── realtime/      hub SSE por empresa e por usuário
├── search/        busca global (consulta os serviços de leads, conversas e oportunidades)
├── security/      JWT, RBAC, bloqueio por assinatura, cifra de segredos, empresa da transação (RLS)
├── tenant/        empresa, dados dela, exclusão e status da assinatura
└── user/          pessoas, vínculos com as empresas e gestão da equipe

backend/src/main/resources/
├── application.yml
└── db/migration/  migrations Flyway

frontend/src/
├── app/           rotas (App Router): (auth) login/cadastro, (app) telas internas, api/ (BFF)
├── components/    ui/ (shadcn), brand/ (logo) e componentes de layout
├── features/      um diretório por funcionalidade (api, componentes, schemas Zod)
├── lib/           cliente HTTP, sessão, formatação
└── types/         tipos do contrato da API
```

Cores, logo, tipografia, textos da interface e voz das apresentações: [identidade-visual.md](../identidade-visual.md).

## 8. NeonDB: pontos de atenção (plano gratuito)

| Ponto | Impacto | Como foi tratado |
|---|---|---|
| **Scale to zero**: o compute suspende após ~5 min ocioso | A primeira requisição depois da pausa tem *cold start* (centenas de ms a poucos segundos) | `connection-timeout` de 30 s; `minimum-idle: 0` e `idle-timeout` curto deixam o pool esvaziar e o compute suspender |
| **Tarefas agendadas** | Uma consulta por minuto impediria o compute de suspender | O `FollowUpReminders` guarda em memória o próximo prazo e só consulta o banco quando ele chega ou quando uma tarefa muda |
| **Limite de conexões** | Pools grandes esgotam o limite | Usar a URL **pooled** (`-pooler`, PgBouncer) e `maximum-pool-size` 5 |
| **PgBouncer em modo transação** | Locks de sessão e alguns comandos não funcionam pelo pooler; um `SET` de sessão pode ir parar em outra conexão | Flyway usa a URL **direta** (`FLYWAY_URL`). A empresa do RLS é definida com `set_config(..., true)`, local à transação |
| **Armazenamento e horas de compute limitados** | Histórico de mensagens cresce rápido | Monitorar; arquivar mensagens antigas ou migrar para plano pago |

Alternativas gratuitas compatíveis (PostgreSQL puro, sem mudar código): **Supabase** (sem *scale to zero*,
mas pausa projetos inativos por uma semana), **Aiven for PostgreSQL** (free tier sempre ligado, pequeno) e
**Railway/Render** (créditos e limites de tempo). Para produção com clientes pagantes, o plano pago do Neon ou
um Postgres gerenciado com instância sempre ligada elimina o *cold start*.

## 9. Limitações conhecidas do MVP

- O `RealtimeHub` mantém conexões **em memória**, então só funciona com uma instância da API. Para escalar,
  use Postgres `LISTEN/NOTIFY` ou Redis Pub/Sub. O `FollowUpReminders` também guarda o próximo prazo em memória: com
  mais de uma instância, uma tarefa criada em outra poderia avisar com atraso. E o `PresenceBoard` só conhece quem está
  ligado à mesma instância.
- O papel do usuário fica no JWT. Mudanças de perfil ou desativação valem a partir do próximo refresh (≤ 15 min).
- As etapas do funil são criadas com o padrão do MVP. Ainda não há endpoint para renomear ou reordenar.
- Mensagens de mídia (imagem, áudio, documento) são registradas, mas o conteúdo não é baixado.
- O dashboard faz as agregações a cada requisição. Com volume alto, vale usar cache ou visões materializadas.

Bugs e ajustes encontrados nos testes e ainda não resolvidos estão em [pendencias.md](../pendencias.md).

## Próximos passos

1. **Rodar localmente**: siga o [README](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/README.md) com `BILLING_ENFORCE_SUBSCRIPTION=false`.
2. **NeonDB**: crie o projeto (região `aws-sa-east-1`) e copie as duas connection strings. Use a *pooled* em
   `DATABASE_URL` (`jdbc:postgresql://ep-...-pooler.../vaultra?sslmode=require`) e a *direta* em `FLYWAY_URL`.
   1. Em `FLYWAY_USERNAME`/`FLYWAY_PASSWORD`, use o papel padrão do projeto (dono das tabelas, ex.: `neondb_owner`).
   2. Suba a API uma vez. As migrations rodam e a V5 cria o papel `vaultra_app` sem login. A API então para,
      porque ainda não consegue conectar com ele.
   3. No SQL Editor do Neon, como o dono, libere o login com uma senha forte (`openssl rand -base64 32`):
      `alter role vaultra_app with login password '<senha>';`. Use esse papel criado por SQL, e não um papel
      criado pelo console: os do console entram no `neon_superuser` com privilégios administrativos. Se o papel
      ignorar o RLS, a API se recusa a subir.
   4. Coloque `DATABASE_USERNAME=vaultra_app` e a senha em `DATABASE_PASSWORD`, suba a API de novo e confira no
      log que ela iniciou (a verificação do RLS roda na inicialização).
3. **Stripe (modo teste)**:
   1. Crie um produto com preço recorrente **por unidade** (assento) e coloque o `price_...` em `STRIPE_PRICE_ID`.
   2. Ative o Customer Portal em *Settings > Billing > Customer portal*, permitindo alterar a quantidade.
   3. Rode `stripe listen --forward-to localhost:8080/api/webhooks/stripe` e copie o `whsec_...`.
   4. Ative `BILLING_ENFORCE_SUBSCRIPTION=true`, crie uma empresa, faça o checkout com o cartão `4242 4242 4242 4242`
      e confira o status `ACTIVE` em Configurações > Assinatura.
   5. Teste a inadimplência com `stripe trigger invoice.payment_failed` (o cliente precisa ser o da empresa).
4. **WhatsApp Cloud API**:
   1. Crie um app *Business* em developers.facebook.com e adicione o produto WhatsApp. Anote o `phone_number_id`
      do número de teste e gere um token (em produção, use um *System User* com token permanente).
   2. Defina `WHATSAPP_APP_SECRET` (App Settings > Basic) e um `WHATSAPP_VERIFY_TOKEN` qualquer.
   3. Exponha a API com HTTPS (túnel) e cadastre o webhook `/api/webhooks/whatsapp`, assinando o campo `messages`.
   4. No CRM, configure o número em Configurações > WhatsApp, mande uma mensagem do seu celular para o número de
      teste e acompanhe a conversa aparecer em tempo real em Atendimento.
   5. Depois disso: templates aprovados (listar e enviar com variáveis), download de mídia, tratamento do nono
      dígito e Embedded Signup para cada empresa conectar o próprio número sem copiar token.
5. **Endurecimento para produção**: rate limiting no login, observabilidade (logs estruturados e métricas), o
   broadcast do SSE entre instâncias e um pipeline de CI rodando `./mvnw verify`. O RLS no Postgres já está
   ativo (seção 2).
