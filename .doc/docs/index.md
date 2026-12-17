---
slug: /
title: Início
sidebar_position: 1
description: Documentação do Vaultra CRM, para desenvolvimento e produto.
---

# Documentação do Vaultra CRM

O Vaultra é um CRM multiempresa (SaaS B2B) para consultorias e empresas de serviços financeiros: leads, funil de
vendas, follow-ups, pós-venda e atendimento pelo WhatsApp num só lugar. Esta documentação é para quem desenvolve e
para quem decide o produto.

## Por onde começar

| Seção | O que tem | Para quem |
| --- | --- | --- |
| [Regras de negócio](./regras-de-negocio/visao-geral.md) | O que o sistema faz em cada módulo, quem pode fazer o quê, limitações e decisões em aberto | Produto e desenvolvimento |
| [Arquitetura](./tecnico/arquitetura.md) | Como o sistema é construído: multi-tenancy e RLS, autenticação, Stripe, WhatsApp, modelo de dados, NeonDB | Desenvolvimento |
| [Identidade visual](./identidade-visual.md) | Logo, cores, tipografia, componentes, textos da interface e voz das apresentações | Design, produto e frontend |
| [Pendências](./pendencias.md) | Bugs, ajustes e decisões de produto encontrados nos testes e ainda não resolvidos | Todos |

## Como contribuir com a documentação

As páginas são arquivos Markdown em `.doc/docs/`. O menu lateral é gerado a partir das pastas.

1. Crie ou edite o `.md` na pasta da seção. A ordem no menu vem do `sidebar_position` no topo do arquivo.
2. Rode o site localmente para conferir:

   ```bash
   cd .doc
   npm install
   npm start      # http://localhost:3001
   ```

3. Antes de abrir o PR, rode `npm run build`. Ele falha se algum link entre páginas ou imagem estiver quebrado.

Convenções:

- **Regra de negócio** é o que o sistema faz, não como: uma regra por item, verificável, com o rótulo da tela seguido
  do valor do código (ex.: Ganho (`WON`)). O que ainda depende de decisão vai em "A confirmar".
- **Links para o código** usam a URL do GitHub (o site não enxerga arquivos fora de `.doc/docs`).
- Os arquivos são Markdown puro (sem HTML nem JSX). Diagramas em blocos ` ```mermaid `.
- Mudou uma regra no código? Atualize a página no mesmo PR.
