---
title: Visão geral
sidebar_position: 1
description: Conceitos do Vaultra CRM, a jornada do lead ao cliente e o mapa das páginas de regras de negócio.
---

# Regras de negócio

O que o Vaultra faz em cada módulo, quem pode fazer o quê e o que ainda não é possível. As regras foram extraídas do
código; quando código e documentação divergirem, o código vale e a página deve ser corrigida.

## Conceitos

| Termo | O que é |
| --- | --- |
| **Empresa** | A cliente do Vaultra que assina o CRM. Cada empresa só enxerga os próprios dados. |
| **Usuário** | Pessoa da equipe da empresa, com um dos perfis: Administrador (`ADMIN_EMPRESA`), Vendedor (`VENDEDOR`) ou Atendente (`ATENDENTE`). Cada usuário ativo ocupa um assento da assinatura. A mesma pessoa pode participar de [várias empresas](./equipe-perfis-e-acesso.md#várias-empresas), com um perfil em cada uma. |
| **Lead** | Pessoa ou empresa interessada nos serviços. Pode ser cadastrado pela equipe ou chegar sozinho pelo WhatsApp. |
| **Interesse** | O serviço que o lead procura, escolhido no catálogo de serviços da empresa. |
| **Oportunidade** | Uma negociação com um lead, com valor e etapa no funil de vendas. |
| **Etapa do funil** | Coluna do funil. Cada etapa é Em andamento (`OPEN`), Ganho (`WON`) ou Perdido (`LOST`). |
| **Cliente** | Lead que fechou negócio (oportunidade em etapa Ganho) ou marcado com o status Cliente (`CUSTOMER`). Não é um cadastro separado: é o próprio lead. |
| **Follow-up** | Tarefa com prazo e responsável, ligada ou não a um lead ou oportunidade. Pode se repetir (revisões, renovações). |
| **Interação** | Registro de um contato com o cliente feito fora do CRM: reunião, ligação, e-mail, nota. |
| **Conversa** | Histórico de mensagens do WhatsApp com um contato, na caixa de atendimento compartilhada da empresa. |
| **Assinatura** | O plano da empresa no Vaultra, cobrado por assento. Sem assinatura ativa, o uso do CRM é bloqueado. |

## Jornada do lead ao cliente

```mermaid
flowchart LR
    W[Mensagem no WhatsApp] --> L
    C[Cadastro pela equipe] --> L
    L[Lead] --> O[Oportunidade no funil]
    O -->|etapa Ganho| CL[Cliente]
    O -->|etapa Perdido| P[Negócio perdido]
    CL --> PV[Pós-venda: interações, revisões, renovações]
    L -.-> F[Follow-ups]
    O -.-> F
    CL -.-> F
```

## Páginas

| Página | Assunto |
| --- | --- |
| [Leads](./leads.md) | Cadastro, status, origem, responsável, qualificação e busca |
| [Funil e oportunidades](./funil-e-oportunidades.md) | Etapas, movimentação, ganho e perda |
| [Catálogo de serviços](./catalogo-de-servicos.md) | Interesses que a empresa oferece e onde são usados |
| [Follow-ups](./follow-ups.md) | Tarefas, prazos, tipos e recorrência |
| [Clientes e pós-venda](./clientes-e-pos-venda.md) | Quem é cliente, retenção e histórico de interações |
| [Dashboard](./dashboard.md) | O que cada indicador conta |
| [Atendimento pelo WhatsApp](./atendimento-whatsapp.md) | Caixa de entrada, janela de 24 h, vínculo com leads |
| [Equipe, perfis e acesso](./equipe-perfis-e-acesso.md) | Cadastro da empresa, login, troca de empresa, perfis e permissões |
| [Assinatura e cobrança](./assinatura-e-cobranca.md) | Plano por assento, status e bloqueio |
| [Busca global](./busca-global.md) | O que a busca do topo encontra e para quem |
| [Notificações](./notificacoes.md) | O que o sino avisa e quem recebe |

Decisões de produto ainda em aberto ficam na seção "A confirmar" de cada página e em [Pendências](../pendencias.md).
