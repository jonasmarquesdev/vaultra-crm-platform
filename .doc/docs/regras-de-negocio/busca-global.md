---
title: Busca global
sidebar_position: 11
description: O que a busca do topo procura, o que cada perfil encontra e o que cada resultado abre.
---

# Busca global

O campo "Buscar leads, conversas e negócios" fica no topo de todas as telas. Ele procura nos três lugares de uma vez e abre o resultado escolhido na tela dele. Em telas estreitas, o campo vira um ícone de lupa.

## Como usar

- Clique no campo ou use o atalho **Ctrl+K** (⌘K no Mac) em qualquer tela.
- A busca começa com 2 caracteres e se refaz enquanto a pessoa digita.
- As setas percorrem os resultados, Enter abre e Esc fecha.

## O que é encontrado

| Grupo | Procura em | O resultado abre |
|---|---|---|
| Leads | Nome, e-mail e telefone (o interesse, só na tela Leads) | O lead, na tela [Leads](./leads.md) |
| Conversas | Nome do contato e telefone | A conversa, no [Atendimento](./atendimento-whatsapp.md) |
| Negócios | Título da oportunidade e nome do lead | A oportunidade, no [Funil](./funil-e-oportunidades.md) |

- Cada grupo mostra até 5 resultados. Leads e negócios vêm dos alterados mais recentemente para os mais antigos; conversas, pela última mensagem. As conversas encerradas também são encontradas.
- O termo vale em qualquer parte do texto e não diferencia maiúsculas, mas diferencia acentos: "joao" não encontra "João".
- Um termo só com números e sinais de telefone é comparado pelos dígitos: "(11) 98888-7777" e "98888" encontram `5511988887777`. Se o termo tiver letras, o telefone não é comparado: "Plano 2" não traz todo telefone que tenha um 2.
- O telefone aparece mascarado nos resultados, mesmo quando a busca foi por ele (ver [Leads](./leads.md#telefone-mascarado)).

## O que cada perfil encontra

A busca não tem regra de acesso própria: cada pessoa encontra só o que já veria na tela de cada módulo.

| Grupo | Administrador | Vendedor e Atendente |
|---|---|---|
| Leads | Todos da empresa | Os próprios e os sem responsável |
| Conversas | Todas | Todas, porque a caixa de atendimento é compartilhada |
| Negócios | Todos da empresa | Só aqueles de que é responsável |

## Limitações atuais

- Não procura em tarefas, interações, anotações nem no texto das mensagens.
- Não há uma página com todos os resultados. Para ver mais de 5 leads, use a busca da tela Leads.
- O histórico do que foi buscado não é guardado.

## Onde está no código

- API `GET /api/search?q=`: [SearchController](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/search/SearchController.java) e [SearchService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/search/SearchService.java), que consulta os serviços de cada módulo.
- Termo digitado como telefone: [PhoneNumbers](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/common/PhoneNumbers.java) (`searchDigits`).
- Tela: [global-search.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/search/components/global-search.tsx).
- Testes: [SearchIT](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/SearchIT.java) e [PhoneNumbersTest](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/common/PhoneNumbersTest.java).
