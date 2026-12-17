<picture>
  <source media="(prefers-color-scheme: dark)" srcset=".doc/identidade-visual/imagens/capa-dark.png">
  <img src=".doc/identidade-visual/imagens/capa.png" alt="Vaultra: Relacionamentos que rendem.">
</picture>

# Vaultra CRM

CRM multi-tenant (SaaS B2B) para equipes comerciais, começando pelo nicho de consultorias financeiras.
Cada empresa cliente tem dados isolados, equipe própria com perfis de acesso e assinatura cobrada via Stripe.

| Camada | Tecnologia |
|---|---|
| API | Java 21, Spring Boot 3.5, Spring Security (JWT + RBAC), Spring Data JPA, Flyway, SSE |
| Web | Next.js (App Router, TypeScript), Tailwind CSS, shadcn/ui, TanStack Table, @dnd-kit, Recharts, React Hook Form + Zod, Sonner |
| Banco | PostgreSQL (NeonDB em produção, Docker em desenvolvimento) |
| Cobrança | Stripe (Checkout, Customer Portal, Webhooks) |
| Mensageria | WhatsApp Business Cloud API |

Documentação (site Docusaurus em `.doc/`, veja [Documentação](#documentação)):

- Regras de negócio de cada módulo: [.doc/docs/regras-de-negocio](.doc/docs/regras-de-negocio/visao-geral.md).
- Arquitetura, modelo de dados e decisões técnicas: [.doc/docs/tecnico/arquitetura.md](.doc/docs/tecnico/arquitetura.md).
- Identidade visual (logo, cores, tipografia, textos da interface e voz das apresentações): [.doc/docs/identidade-visual.md](.doc/docs/identidade-visual.md).

## Apresentação

<video controls poster=".doc/identidade-visual/videos/vaultra-apresentacao-capa.jpg" src="https://raw.githubusercontent.com/jonasmarquesdev/vaultra-crm-platform/development/.doc/identidade-visual/videos/vaultra-apresentacao-3d-v7.mp4"></video>

Vídeo de 1 min 12 s com dados fictícios: leads, funil de vendas, clientes e pós-venda, atendimento pelo WhatsApp e dashboard.

## Estrutura

```
backend/    API Spring Boot (módulos por funcionalidade em com.vaultra.crm.*)
frontend/   Aplicação Next.js (BFF + interface)
.doc/       Documentação: site Docusaurus, páginas em .doc/docs/ e identidade visual
docker-compose.yml   Postgres local
```

## Rodando localmente

Pré-requisitos: JDK 21, Node.js 20+, Docker (ou um PostgreSQL 15+ acessível).

1. **Banco**

   ```bash
   docker compose up -d postgres
   ```

   A API conecta com o papel `vaultra_app`, sujeito ao Row-Level Security, e as migrations usam o dono das
   tabelas (`vaultra`). O compose cria o `vaultra_app` na primeira inicialização do volume. Se o volume já
   existia antes da migration V5, crie o papel uma vez:

   ```bash
   docker compose exec -T postgres psql -U vaultra -d vaultra < docker/postgres/01-papel-da-api.sql
   ```

2. **API** (porta 8080). O Maven Wrapper baixa o Maven na primeira execução.

   ```bash
   cd backend
   cp .env.example .env    # preencha JWT_SECRET e APP_ENCRYPTION_KEY (comandos openssl no arquivo)
   ./mvnw spring-boot:run   # Windows: mvnw.cmd spring-boot:run
   ```

   As migrations do Flyway rodam na inicialização. Com `BILLING_ENFORCE_SUBSCRIPTION=false` o CRM funciona
   sem Stripe configurado. Se o seu `.env` é anterior ao RLS, ajuste `DATABASE_USERNAME`/`DATABASE_PASSWORD` para
   `vaultra_app` e inclua `FLYWAY_USERNAME`/`FLYWAY_PASSWORD` (veja o `.env.example`). Com o dono das tabelas ou
   um superusuário, a API se recusa a subir.

3. **Web** (porta 3000)

   ```bash
   cd frontend
   cp .env.example .env.local
   npm install
   npm run dev
   ```

   Acesse http://localhost:3000/cadastro para criar a primeira empresa (o usuário vira `ADMIN_EMPRESA`).

## Testes

```bash
cd backend
./mvnw test     # unitários (JUnit 5 + AssertJ), segundos
./mvnw verify   # unitários + integração (*IT.java)
cd ../frontend && npm run lint && npm run build
```

Os testes de integração (`backend/src/test/java/com/vaultra/crm/integration`) sobem a aplicação completa em
porta aleatória com `@SpringBootTest` e fazem chamadas HTTP reais. O banco é um **PostgreSQL 17 embutido**
(embedded-postgres da Zonky; os binários vêm pelo Maven, sem Docker), com as migrations do Flyway aplicadas
pelo superusuário e a aplicação conectada como `vaultra_app`, como em produção.
A WhatsApp Cloud API é simulada por um servidor HTTP local, e os webhooks do Stripe e da Meta são assinados
com HMAC como em produção. Eles cobrem:

- autenticação e refresh token;
- bloqueio por assinatura e assentos;
- isolamento entre empresas e RBAC;
- Row-Level Security (toda tabela com `tenant_id` protegida, consultas sem filtro só veem a própria empresa);
- leads, funil, follow-ups e dashboard;
- WhatsApp (entrada, envio, status, janela de 24h);
- SSE.

## Webhooks em desenvolvimento

- **Stripe:** `stripe listen --forward-to localhost:8080/api/webhooks/stripe` e copie o `whsec_...` exibido
  para `STRIPE_WEBHOOK_SECRET`. Para simular: `stripe trigger checkout.session.completed`.
- **WhatsApp:** a Meta exige HTTPS público. Exponha a API com um túnel (ex.: `cloudflared tunnel --url
  http://localhost:8080`) e cadastre `https://<túnel>/api/webhooks/whatsapp` no app da Meta, com o mesmo
  `WHATSAPP_VERIFY_TOKEN`.

Passo a passo completo (NeonDB, Stripe e WhatsApp) em [.doc/docs/tecnico/arquitetura.md#próximos-passos](.doc/docs/tecnico/arquitetura.md#próximos-passos).

## Documentação

As páginas ficam em `.doc/docs/` (Markdown) e viram um site com busca, menu por seção e diagramas Mermaid:

```bash
cd .doc
npm install
npm start        # http://localhost:3001 (a porta 3000 é do frontend)
npm run build    # falha se houver link entre páginas ou imagem quebrada
```

Como escrever e organizar as páginas: [.doc/docs/index.md](.doc/docs/index.md).
