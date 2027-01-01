---
title: Catálogo de serviços
sidebar_position: 4
description: "Como cada empresa monta e mantém o catálogo de interesses e serviços, e onde ele é usado."
---

# Catálogo de serviços

O catálogo é a lista de serviços que a empresa oferece (ex.: "Previdência privada", "BPO financeiro"). Cada lead pode ter um desses itens como interesse principal, o que permite filtrar e comparar resultados por serviço. O administrador mantém o catálogo em Configurações › Serviços, no quadro "Catálogo de interesses".

## Catálogo inicial

O catálogo nasce no cadastro da empresa. Na tela de cadastro, a pessoa escolhe a área de atuação ("Sua consultoria atua com"), e cada área traz uma lista de sugestões:

| Área (tela) | Valor | Itens sugeridos |
|---|---|---|
| Planejamento Financeiro & Patrimonial | `PLANEJAMENTO` | Planejamento financeiro; Planejamento patrimonial e sucessório; Previdência privada; Seguros e proteção; Aposentadoria |
| Consultoria de Investimentos | `INVESTIMENTOS` | Consultoria de investimentos; Carteira administrada; Renda fixa; Renda variável; Investimentos no exterior |
| BPO / Gestão Empresarial | `BPO` | BPO financeiro; Fluxo de caixa; Contas a pagar e receber; Planejamento tributário; Crédito empresarial |
| Misto (padrão) | `MISTO` | Planejamento financeiro; Investimentos; Previdência privada; Seguros; Consórcio; BPO financeiro |

- Na própria tela de cadastro, dá para remover sugestões e acrescentar itens. A tela não deixa remover o último item.
- Trocar a área descarta os ajustes feitos e volta para as sugestões da nova área.
- Itens editados no cadastro seguem as mesmas regras de nome: até 80 caracteres cada e no máximo 50 itens.
- Itens vazios são descartados, os espaços nas pontas são removidos e, entre itens repetidos (sem diferenciar maiúsculas), fica só o primeiro.
- Todos os itens nascem ativos, na ordem em que aparecem na tela.
- As empresas que já existiam quando o catálogo foi criado receberam a lista Misto.

```mermaid
flowchart TD
    A["Cadastro da empresa"] --> B{"A pessoa ajustou os itens na tela?"}
    B -- Sim --> C["Catálogo = itens ajustados"]
    B -- Não --> D{"Escolheu uma área?"}
    D -- Sim --> E["Catálogo = sugestões da área"]
    D -- Não --> F["Catálogo = sugestões da área Misto"]
```

## Itens

- Cada item tem só um nome, uma posição e a indicação de ativo ou desativado.
- O nome é obrigatório e tem até 80 caracteres. Espaços nas pontas são removidos. A tela exige pelo menos 2 caracteres.
- O nome é único na empresa, sem diferenciar maiúsculas: "Seguros" e "seguros" conflitam. O sistema recusa com a mensagem "Já existe um item com este nome no catálogo".
- A regra de nome único vale também contra itens desativados. Para usar de novo o nome de um item desativado, reative o item.
- O catálogo tem no máximo 50 itens por empresa, contando ativos e desativados. Acima disso, o sistema recusa novos itens.
- Um item novo entra no fim da lista, ativo.
- Renomear é permitido a qualquer momento. O novo nome aparece em todos os leads que usam o item, porque o lead guarda a referência ao item, não o texto.
- Itens não são excluídos (ver [Ativar e desativar](#ativar-e-desativar)).

## Ordem

- A ordem do catálogo é a usada nos formulários e filtros.
- Na tela, as setas sobem ou descem um item uma posição por vez.
- Se a reordenação falhar, a lista volta para a ordem anterior e a tela mostra o erro.
- Pela API, a nova ordem precisa trazer todos os itens do catálogo, cada um uma vez. Lista com item faltando, repetido ou de outra empresa é recusada com a mensagem "A nova ordem precisa conter todos os itens do catálogo, uma vez cada".

## Ativar e desativar

- Não existe exclusão de item, só desativação. Assim o interesse dos leads antigos não se perde.
- Um item desativado:
  - some das opções do campo Interesse ao cadastrar ou editar um lead;
  - continua no lead que já o tinha, marcado como "(desativado)";
  - não pode ser escolhido de novo para um lead que trocou de interesse;
  - continua nos filtros por interesse, marcado como "(desativado)";
  - continua contando no limite de 50 itens.
- Reativar o item faz ele voltar a aparecer no campo Interesse.
- Se todos os itens estiverem desativados, o campo Interesse de um lead novo oferece só "Não informado".
- A tela mostra quantos itens estão ativos (ex.: "5 de 6 itens ativos").

## Onde o catálogo é usado

- **Leads**: campo Interesse do formulário (só itens ativos) e filtro por interesse na lista (todos os itens). Regras em [Leads](./leads.md#interesse).
- **Funil**: o card da oportunidade mostra o interesse do lead, e o quadro tem filtro por interesse (ver [Funil e oportunidades](./funil-e-oportunidades.md)).
- **Clientes**: filtro por interesse (ver [Clientes e pós-venda](./clientes-e-pos-venda.md)).
- **Dashboard**: filtro por interesse e comparação de resultados por interesse no período escolhido. Itens ativos aparecem mesmo sem dados; itens desativados aparecem só se tiverem leads ou oportunidades ganhas; leads sem interesse aparecem numa linha própria. Detalhes em [Dashboard](./dashboard.md).

## Quem pode fazer o quê

| Ação | Administrador | Vendedor | Atendente |
|---|---|---|---|
| Usar o catálogo (campo Interesse e filtros) | Sim | Sim | Sim |
| Abrir Configurações › Serviços | Sim | Não: o menu não aparece e a página mostra "Acesso restrito" | Não: o menu não aparece e a página mostra "Acesso restrito" |
| Criar, renomear, ativar, desativar e reordenar itens | Sim | Não: o sistema recusa | Não: o sistema recusa |

- A área de atuação e os itens iniciais são escolhidos por quem cria a conta da empresa, que se torna o administrador.
- Nenhuma empresa vê nem altera o catálogo de outra.
- Os perfis estão descritos em [Equipe, perfis e acesso](./equipe-perfis-e-acesso.md).

## Limitações atuais

- Não dá para excluir itens. Como o limite de 50 conta os desativados, uma empresa que chegou a 50 itens só consegue um item "novo" renomeando um existente.
- Cada lead tem um único interesse.
- O interesse fica no lead, não na oportunidade: todas as oportunidades de um lead aparecem com o mesmo interesse, mesmo que sejam de serviços diferentes.
- Os itens têm só nome: não há descrição, preço nem categoria.
- Na tela, a reordenação é feita uma posição por vez, sem arrastar.
- Quem já está com o sistema aberto pode continuar vendo a versão anterior do catálogo por alguns minutos, porque a tela guarda a lista por 5 minutos. Recarregar a página mostra a versão atual.

## A confirmar

- **Mensagem do limite de itens**: ao chegar a 50 itens, a mensagem diz "Desative ou renomeie um item existente", mas desativar não libera vaga, porque o limite conta os itens desativados. Decidir se o limite deve contar só os ativos ou se a mensagem deve mudar.

## Onde está no código

- [CatalogService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/catalog/CatalogService.java): limite de itens, nome único, ordem, ativação e catálogo inicial (`createInitialCatalog`).
- [CatalogController.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/catalog/CatalogController.java): permissões (leitura para todos, alteração só para o administrador).
- [CatalogPreset.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/catalog/CatalogPreset.java): áreas de atuação e itens sugeridos.
- [CatalogItem.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/catalog/CatalogItem.java), [CatalogDtos.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/catalog/CatalogDtos.java): entidade e validações.
- [AuthService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/auth/AuthService.java), [AuthDtos.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/auth/AuthDtos.java): cadastro da empresa com área e itens iniciais.
- [LeadService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/lead/LeadService.java): regra do item desativado no lead (`resolveInterest`).
- [V2__catalogo_de_interesses.sql](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V2__catalogo_de_interesses.sql): tabela `catalog_items`, nome único e carga inicial das empresas existentes.
- [catalog-settings.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/catalog/components/catalog-settings.tsx), [interest-select.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/catalog/components/interest-select.tsx), [catalog-preset-picker.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/catalog/components/catalog-preset-picker.tsx): tela de Serviços, campo Interesse e escolha da área no cadastro.
- Testes: [CatalogIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/CatalogIT.java).
