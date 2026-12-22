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

**Documentação e vídeo de apresentação: [vaultra-docs.vercel.app](https://vaultra-docs.vercel.app)**

As mesmas páginas, aqui no repositório (site Docusaurus em `.doc/`, veja [Documentação](#documentação)):

- Regras de negócio de cada módulo: [.doc/docs/regras-de-negocio](.doc/docs/regras-de-negocio/visao-geral.md).
- Arquitetura, modelo de dados e decisões técnicas: [.doc/docs/tecnico/arquitetura.md](.doc/docs/tecnico/arquitetura.md).
- Tecnologias e versões: [.doc/docs/tecnico/tecnologias.md](.doc/docs/tecnico/tecnologias.md).
- Identidade visual (logo, cores, tipografia, textos da interface e voz das apresentações): [.doc/docs/identidade-visual.md](.doc/docs/identidade-visual.md).

## Estrutura

```
backend/    API Spring Boot (módulos por funcionalidade em com.vaultra.crm.*) e o compose.yaml do Postgres local
frontend/   Aplicação Next.js (BFF + interface)
.doc/       Documentação: site Docusaurus, páginas em .doc/docs/ e identidade visual
```

## Rodando localmente

Pré-requisitos: JDK 21, Node.js 20+ e Docker (Docker Desktop no Windows e no macOS).

1. **API** (porta 8080). Um comando abre o Docker Desktop, se estiver fechado, e sobe o Postgres e a API:

   ```bash
   cd backend
   docker desktop start && ./mvnw spring-boot:run
   ```

   Funciona no bash, no zsh e no PowerShell 7; no cmd, troque `./mvnw` por `mvnw`. Com o Docker Engine no Linux,
   sem o Docker Desktop, rode só `./mvnw spring-boot:run`. O Maven Wrapper baixa o Maven na primeira execução.
   O `backend/.env` é opcional: o perfil `dev` já traz chaves de desenvolvimento, e o arquivo só serve para trocar
   alguma configuração (modelo em [.env.example](backend/.env.example)).

   O `spring-boot:run` ativa o perfil `dev` ([application-dev.yml](backend/src/main/resources/application-dev.yml)),
   que usa o [suporte a Docker Compose do Spring Boot](https://docs.spring.io/spring-boot/reference/features/dev-services.html):
   ao subir, a API roda `docker compose up` com o [compose.yaml](backend/compose.yaml) da pasta `backend` e
   espera o Postgres ficar pronto; ao encerrar, roda `docker compose stop`. Os dados ficam no volume e sobrevivem
   entre execuções. Em seguida as migrations do Flyway rodam, e o perfil `dev` acrescenta os dados de demonstração.
   A subida leva uns 30 segundos: espere `Started VaultraCrmApplication` no terminal antes de entrar na web.

   A API conecta com o papel `vaultra_app`, sujeito ao Row-Level Security, e as migrations usam o dono das
   tabelas (`vaultra`). O script [01-papel-da-api.sql](backend/docker/postgres/01-papel-da-api.sql) cria o
   `vaultra_app` na primeira inicialização do volume. Se o volume já existia antes da migration V5, crie o papel
   uma vez, na pasta `backend`, com
   `docker compose exec -T postgres psql -U vaultra -d vaultra < docker/postgres/01-papel-da-api.sql`.

   **Porta 5432 ocupada** por um PostgreSQL instalado: defina `POSTGRES_PORT` no `backend/.env`. O compose e o
   perfil `dev` leem a porta desse arquivo.

2. **Dados de demonstração.** Na primeira subida entra a Ipê Consultoria do vídeo de apresentação: 248 leads,
   funil, clientes e conversas, em [R__dados_de_demonstracao.sql](backend/src/main/resources/db/dev/R__dados_de_demonstracao.sql),
   uma migration que só roda no perfil `dev`.

   - **Login:** `helena.duarte@exemplo.com.br` (administradora), senha `vaultra-demo`. Os vendedores estão no
     topo do arquivo.
   - **Duas empresas:** a Helena também é vendedora na Jatobá Planejamento. Para trocar, clique no cartão da
     empresa, no topo da barra lateral.
   - **Datas:** são relativas ao dia da carga. Para ter "hoje" de novo, recrie o banco com
     `docker compose down -v`, na pasta `backend`, e suba a API.
   - **WhatsApp:** o canal da demonstração fica inativo; enviar mensagem avisa que o WhatsApp não está configurado.

3. **Web** (porta 3000)

   ```bash
   cd frontend
   cp .env.example .env.local
   npm install
   npm run dev
   ```

   Acesse http://localhost:3000 e entre com o login de demonstração, ou crie outra empresa em
   http://localhost:3000/cadastro (o usuário vira `ADMIN_EMPRESA`).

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
- pessoa em várias empresas: login, troca, criação de outra empresa, sessões, equipe e a migração dos usuários antigos;
- Row-Level Security (toda tabela com `tenant_id` protegida, consultas sem filtro só veem a própria empresa);
- leads, funil, follow-ups, busca global e dashboard;
- notificações (destinatários, prazo das tarefas, leitura e limpeza);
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

As páginas ficam em `.doc/docs/` (Markdown) e viram um site com busca, menu por seção e diagramas Mermaid, no ar em
[vaultra-docs.vercel.app](https://vaultra-docs.vercel.app). A Vercel publica de novo a cada push na `development` (Root Directory: `.doc`).

Para rodar localmente:

```bash
cd .doc
npm install
npm start        # http://localhost:3001 (a porta 3000 é do frontend)
npm run build    # falha se houver link entre páginas ou imagem quebrada
```

Como escrever e organizar as páginas: [.doc/docs/index.mdx](.doc/docs/index.mdx).
