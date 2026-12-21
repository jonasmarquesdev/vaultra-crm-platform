---
sidebar_label: Tecnologias
sidebar_position: 2
description: Stack do Vaultra com versões e o papel de cada peça no backend, frontend, banco, integrações e documentação.
---

# Tecnologias — Vaultra CRM

O que o Vaultra usa, em qual versão e para quê. Como as peças se ligam está em [Arquitetura](./arquitetura.md).

As versões vêm do [pom.xml](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/pom.xml) e do
[package.json](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/package.json). Atualizou
uma dependência? Atualize esta página no mesmo PR.

| Camada | Tecnologia |
| --- | --- |
| API | Java 21, Spring Boot 3.5, Spring Security (JWT e RBAC), Spring Data JPA, Flyway, SSE |
| Web | Next.js 16 (App Router e BFF), React 19, TypeScript, Tailwind CSS 4, shadcn/ui |
| Banco | PostgreSQL 17 (NeonDB em produção, Docker em desenvolvimento) |
| Cobrança | Stripe |
| Mensageria | WhatsApp Business Cloud API (Meta) |
| Documentação | Docusaurus 3 |

## Backend (API)

| Tecnologia | Versão | Para que serve |
| --- | --- | --- |
| Java | 21 (LTS) | Linguagem da API. |
| Spring Boot | 3.5.16 | Base da aplicação: Spring Framework 6.2 e Tomcat 10.1 embutido. |
| Spring Security e OAuth2 Resource Server | 6.5 | Autenticação por JWT (HS256, com Nimbus JOSE), perfis de acesso (RBAC) e bloqueio por assinatura. Senhas com BCrypt. |
| Spring Data JPA e Hibernate | Hibernate 6.6 | Entidades e repositórios. O Hibernate só valida o schema (`ddl-auto: validate`) e não cria tabelas. |
| JdbcClient (Spring) | 6.2 | SQL direto onde o JPA atrapalha: dashboard, clientes, interações e as funções do RLS. |
| Flyway | 11.7 | Migrações em `db/migration`. É o dono do schema e roda com o usuário dono das tabelas. |
| Driver PostgreSQL e HikariCP | 42.7 e 6.3 | Conexão com o banco e pool de conexões. |
| Bean Validation | Do Spring Boot | Validação dos dados de entrada nos DTOs. |
| Stripe Java | 34.2.0 | Checkout, Customer Portal e validação dos webhooks da Stripe. |
| RestClient (Spring) | 6.2 | Chamadas à WhatsApp Cloud API (Graph API `v23.0` por padrão). |
| SSE (`SseEmitter`) | Do Spring | Eventos em tempo real para o navegador, com heartbeat a cada 25 s. |
| Agendamento (`@Scheduled`) | Do Spring | Heartbeat do SSE, aviso de tarefas no prazo e limpeza diária dos refresh tokens vencidos e das notificações antigas. |
| Spring Boot Actuator | Do Spring Boot | Só o `/actuator/health` fica exposto. |
| Maven | 3.9.16 | Build, pelo wrapper (`mvnw`). Ninguém precisa instalar o Maven. |

**Testes do backend**

| Tecnologia | Versão | Para que serve |
| --- | --- | --- |
| JUnit 5 e AssertJ | Do Spring Boot | Testes unitários e de integração. |
| Spring Security Test | 6.5 | Requisições autenticadas nos testes. |
| Embedded Postgres (Zonky) | 2.2.3, com PostgreSQL 17.12 | Um PostgreSQL real e descartável nos testes de integração, sem Docker. |
| Maven Failsafe | Do Spring Boot | `mvn test` roda só os unitários; `mvn verify` roda também os `*IT.java`. |

## Frontend (web)

| Tecnologia | Versão | Para que serve |
| --- | --- | --- |
| Next.js | 16.5.1 | App Router. Os Route Handlers fazem o papel de BFF: guardam os tokens em cookies httpOnly e repassam as chamadas para a API. |
| React | 19.3.1 | Interface. |
| TypeScript | 5.9 | Tipagem do frontend inteiro. |
| Tailwind CSS | 4.3.3 | Estilos, com os tokens de cor da [identidade visual](../identidade-visual.md) em `globals.css`. |
| shadcn/ui e Radix UI | 4.24 e 1.8 | Componentes da interface em `components/ui`, acessíveis por padrão. |
| lucide-react | 1.91 | Ícones. |
| TanStack Query | 5.108 | Busca e cache dos dados da API, atualizado também pelos eventos SSE. |
| TanStack Table | 9.3 | Tabelas de leads e de clientes. |
| @dnd-kit | 6.3 | Arrastar oportunidades entre as etapas do funil. |
| Recharts | 3.8 | Gráficos do dashboard. |
| React Hook Form e Zod | 7.93 e 4.6 | Formulários e validação. |
| Sonner | 2.0 | Avisos rápidos (toasts). |
| ESLint | 10 | Lint, com a configuração do Next.js. |

O frontend pede Node.js 20.9 ou superior.

## Banco de dados e infraestrutura

| Tecnologia | Versão | Para que serve |
| --- | --- | --- |
| PostgreSQL | 17 | Banco único, compartilhado entre as empresas, com isolamento por `tenant_id` e RLS. |
| NeonDB | Postgres 17 | Banco de produção, com pooler (PgBouncer em modo transação). Pontos de atenção em [Arquitetura](./arquitetura.md#8-neondb-pontos-de-atenção-plano-gratuito). |
| Docker Compose | `postgres:17-alpine` | Banco local de desenvolvimento. Cria o papel `vaultra_app` usado pela API na primeira inicialização. |

## Serviços externos

| Serviço | Para que serve |
| --- | --- |
| Stripe | Assinatura por assento: Checkout, Customer Portal e webhooks. Detalhes em [Arquitetura](./arquitetura.md#4-cobrança-stripe). |
| WhatsApp Business Cloud API (Meta) | Envio e recebimento de mensagens no Atendimento. Detalhes em [Arquitetura](./arquitetura.md#5-whatsapp-business-cloud-api). |

## Documentação

| Tecnologia | Versão | Para que serve |
| --- | --- | --- |
| Docusaurus | 3.10.2 | Este site, gerado a partir dos arquivos Markdown em `.doc/docs`. |
| Mermaid | Do Docusaurus | Diagramas escritos em texto, dentro das páginas. |
| docusaurus-search-local | 0.55.3 | Busca em português, sem serviço externo. |
| Vercel | Serviço | Publica este site em [vaultra-docs.vercel.app](https://vaultra-docs.vercel.app) a cada push na `development`. |
