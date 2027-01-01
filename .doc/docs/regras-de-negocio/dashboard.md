---
title: Dashboard
sidebar_position: 7
description: Definição exata de cada indicador do dashboard, período, escopo por perfil, filtro por interesse, desempenho da equipe e quebra por interesse.
---

# Dashboard

O dashboard é a tela de entrada depois do login. Ele resume leads, oportunidades e follow-ups. O administrador vê a empresa inteira e o desempenho de cada membro; vendedor e atendente veem só os próprios números.

## Período

O seletor no topo tem quatro opções: 7, 30 e 90 dias e Tudo. A tela abre sempre em 30 dias.

O período vale para o que acontece no tempo. O que é situação de agora não muda.

| Muda com o período | Não muda |
|---|---|
| Leads novos, pela data de cadastro | Total de leads |
| Ganhos e perdidos (quantidade e valor), pela data de fechamento | Valor em pipeline e oportunidades em aberto |
| Taxa de conversão e Resultado dos fechamentos | Follow-ups hoje e atrasados |
| Colunas Ganho e Perdido dos gráficos por etapa | Colunas das etapas em andamento |
| Leads por interesse: leads novos e vendas ganhas | |
| Equipe: leads novos, ganhos e valor ganho | Equipe: em aberto e follow-ups |

- Os dias são de calendário, no fuso da empresa: "30 dias" é hoje inteiro mais os 29 dias anteriores, desde 00:00. A contagem de leads novos no topo da tela [Leads](./leads.md#busca-filtros-e-ordenação) segue a mesma regra.
- Tudo considera o histórico inteiro da empresa.
- O fechamento é o registrado ao mover a oportunidade para Ganho ou Perdido. Sem essa data, vale a última alteração dela.
- Uma oportunidade reaberta deixa de contar como ganha ou perdida, em qualquer período.
- O texto sob o título diz o que está na tela: "Resumo da Ipê Consultoria nos últimos 30 dias" para o administrador e "Seus indicadores nos últimos 30 dias" para os demais. Com o filtro por interesse, termina em "filtrado por interesse".

## Indicadores

Os cinco cartões do topo:

| Cartão na tela | Número principal | Texto abaixo |
|---|---|---|
| Leads | Quantidade de leads, de qualquer status (inclusive Cliente e Desqualificado). | "N novos em 30 dias": leads cadastrados no período escolhido. Em Tudo, "Total da base". |
| Valor em pipeline | Soma do valor das oportunidades que estão em etapas do tipo Em andamento (`OPEN`). | "N oportunidades em aberto": quantidade dessas oportunidades. |
| Ganhos | Soma do valor das oportunidades ganhas (etapas do tipo `WON`) no período. | "N negócios fechados": quantidade dessas oportunidades. |
| Taxa de conversão | Ganhas ÷ (ganhas + perdidas) no período, contando oportunidades (não valores). Quando nada fechou no período, mostra "—" e "Nenhum negócio encerrado", porque 0% pareceria que tudo foi perdido. | "N ganhos × M perdidos". Uma barra ao lado do número mostra a mesma proporção. |
| Follow-ups hoje | Follow-ups pendentes com prazo entre 00:00 de hoje e 00:00 de amanhã, no fuso da empresa. | "N atrasados": follow-ups pendentes com prazo antes de agora, de qualquer dia. O texto fica em destaque quando N é maior que zero; com zero, mostra "Nenhum atrasado". |

Fórmula da conversão:

```
Taxa de conversão = ganhas no período ÷ (ganhas no período + perdidas no período)
```

- Etapas do tipo Perdido têm o valor `LOST`. Tipos de etapa em [Funil e oportunidades](./funil-e-oportunidades.md).
- Todos os números de oportunidade usam a etapa **atual**. Uma oportunidade que sai de Ganho deixa de contar como ganha.
- "Follow-ups hoje" e "atrasados" se sobrepõem: uma tarefa de hoje com horário já vencido conta nos dois. As mesmas regras valem para as abas Hoje e Atrasados de [Follow-ups](./follow-ups.md).

## Gráficos

Abaixo dos cartões, a tela segue esta ordem. Em telas largas, Leads por interesse e Desempenho da equipe ficam lado a lado. Para quem não é administrador, Leads por interesse ocupa a largura toda.

| Gráfico na tela | O que mostra |
|---|---|
| Leads por interesse | Ver [Quebra por interesse](#quebra-por-interesse). |
| Desempenho da equipe | Só para o administrador. Ver [Desempenho por membro](#desempenho-por-membro). |
| Oportunidades por etapa | Uma barra por etapa do funil, na ordem do funil, com a quantidade de oportunidades. Nas etapas em andamento, as que estão nela agora; em Ganho e Perdido, as que fecharam no período. Etapas vazias aparecem com zero. |
| Valor por etapa | A soma do valor das mesmas oportunidades. |
| Resultado dos fechamentos | Ganhas × perdidas no período, com a taxa de conversão no centro. Sem nenhuma, mostra "Nenhuma oportunidade encerrada nos últimos 30 dias.". |

- As cores seguem o tipo da etapa: em andamento, ganho e perdido.
- O valor de uma oportunidade é o valor cadastrado nela, sem ponderação por probabilidade.

## Escopo por perfil

O que entra em cada número depende do perfil de quem abre o dashboard. Perfis em [Equipe, perfis e acesso](./equipe-perfis-e-acesso.md).

| Números | Administrador | Vendedor / Atendente |
|---|---|---|
| Leads e novos leads | Todos os leads da empresa | Leads em que é responsável **e** leads sem responsável |
| Valor em pipeline, Ganhos, Taxa de conversão e gráficos por etapa | Todas as oportunidades da empresa | Só as oportunidades em que é responsável |
| Follow-ups hoje e atrasados | Todos os follow-ups da empresa | Só os atribuídos a si |
| Leads por interesse | Leads e vendas ganhas da empresa | Leads próprios e sem responsável; vendas ganhas só das próprias oportunidades |
| Desempenho da equipe | Aparece | Não aparece |

- Vendedor e atendente têm as mesmas regras.

## Filtro por interesse

- O seletor "Todos os interesses" lista todos os itens do catálogo, inclusive os desativados (marcados como "(desativado)"). Catálogo em [Catálogo de serviços](./catalogo-de-servicos.md).
- O filtro usa o interesse **atual** do lead.
- Com um interesse escolhido:

| Parte do dashboard | Efeito |
|---|---|
| Leads e leads novos | Só leads com esse interesse. |
| Oportunidades (cartões e gráficos por etapa) | Só oportunidades cujo lead tem esse interesse. |
| Follow-ups hoje e atrasados | Só follow-ups vinculados a um lead com esse interesse. Follow-ups sem lead deixam de contar. |
| Desempenho da equipe | Cada coluna passa a usar as mesmas restrições acima. |
| Leads por interesse | **Não muda.** O gráfico é a comparação entre interesses. |

- O filtro se soma ao período.

## Desempenho por membro

Tabela "Desempenho da equipe", visível só para o administrador.

- Lista todos os membros **ativos** da empresa, de qualquer perfil (inclusive administradores), do maior valor ganho no período para o menor. Empate: mais ganhos primeiro, depois ordem alfabética.
- O troféu marca quem tem o maior valor ganho no período. Com empate no valor, todos os empatados recebem. Se ninguém ganhou nada, não há troféu.
- A barra sob cada pessoa compara o valor ganho dela com o da primeira colocada.

| Coluna na tela | Definição |
|---|---|
| Membro | Nome e [cargo](./equipe-perfis-e-acesso.md#gestão-da-equipe). Sem cargo, o perfil. |
| Leads novos | Leads cadastrados no período em que o membro é o responsável hoje. Em Tudo, a coluna se chama "Leads" e conta todos. |
| Em aberto | Oportunidades do membro em etapas do tipo Em andamento. |
| Ganhos | Oportunidades do membro ganhas no período. |
| Valor ganho | Soma do valor dessas oportunidades ganhas. |
| Follow-ups | Follow-ups pendentes atribuídos ao membro, de qualquer data. O "N atrasados" abaixo mostra quantos têm prazo antes de agora. |

- A linha **Outros** junta o que não é de nenhum membro ativo: leads sem responsável e registros de quem saiu da equipe. Ela fica por último, sem troféu nem barra, e só aparece quando tem algo.
- A linha **Total** soma todas as linhas, inclusive Outros. Por isso ela bate com os cartões: leads novos, oportunidades em aberto, negócios fechados e Ganhos.

## Quebra por interesse

Gráfico "Leads por interesse", com uma barra por item. No fim dela aparecem os leads e as vendas ganhas daquele interesse ("52 · 6 ganhas"). Passar o mouse mostra também o valor ganho.

- Leads: quantidade de leads novos no período com aquele interesse atual. Em Tudo, todos os leads.
- Vendas ganhas: quantidade e soma do valor das oportunidades ganhas no período cujo lead tem aquele interesse atual. O lead pode ser antigo, então um interesse pode ter mais vendas do que leads novos.
- Ordem: a mesma do catálogo.
- Itens ativos aparecem sempre, mesmo zerados (mostra o que ninguém procura).
- Itens desativados só aparecem se tiverem leads ou vendas ganhas, com "(desativado)" no nome.
- A linha "Sem interesse" (leads sem interesse informado) só aparece se tiver leads ou vendas ganhas, e fica por último.
- Sem nenhum dado, o gráfico mostra "Nenhum lead novo e nenhuma venda ganha nos últimos 30 dias.". Em Tudo, "Nenhum lead com interesse informado ainda.".
- O filtro por interesse não afeta este gráfico. O escopo por perfil, sim.

## Fuso horário e atualização

- O período e "Follow-ups hoje" usam o dia no fuso horário da empresa. O fuso é definido no cadastro da empresa (padrão `America/Sao_Paulo`) e não há tela para alterá-lo.
- "Atrasados" compara com o instante atual e não depende do fuso.
- A tela recarrega os números sozinha a cada 60 segundos. O botão "Atualizar" recarrega na hora.

## Quem pode fazer o quê

| Ação | Administrador | Vendedor / Atendente |
|---|---|---|
| Ver o dashboard | Sim, da empresa inteira | Sim, com os próprios números (ver [Escopo por perfil](#escopo-por-perfil)) |
| Escolher o período e filtrar por interesse | Sim | Sim |
| Ver Desempenho da equipe | Sim | Não |

## Limitações atuais

- Não dá para escolher datas livres nem um mês fechado, só os últimos 7, 30 ou 90 dias.
- Não há comparação com o período anterior nem gráfico de evolução.
- O período e o filtro por interesse não ficam salvos: ao voltar para a tela, ela abre em 30 dias, com todos os interesses.
- Não há filtro por membro nos cartões; o administrador compara membros só pela tabela Desempenho da equipe.
- Não há filtro para leads "Sem interesse"; eles aparecem apenas no gráfico Leads por interesse.
- Os números usam a etapa, o responsável e o interesse atuais. Passar um lead ou uma oportunidade para outra pessoa leva junto o resultado, mesmo de períodos passados.
- A taxa de conversão conta oportunidades, não valores, e não distingue o motivo da perda.
- Não há exportação dos números.

## A confirmar

- **Leads do vendedor incluem os sem responsável.** O cartão Leads (e o gráfico Leads por interesse) de vendedor e atendente soma os leads deles e os sem responsável, enquanto as oportunidades contam só as próprias. Já registrado no item 6 de [Pendências](../pendencias.md).
- **Follow-ups hoje e atrasados se sobrepõem.** Uma tarefa de hoje com horário vencido conta nos dois números. Ver também [Follow-ups](./follow-ups.md#a-confirmar).

## Onde está no código

- Consultas de todos os indicadores, período, escopo por perfil e filtro por interesse: [DashboardService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/dashboard/DashboardService.java)
- Endpoint `GET /api/dashboard?days=30&interestId=...` (de 1 a 3.650 dias; sem `days`, todo o histórico): [DashboardController.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/dashboard/DashboardController.java)
- Início do período no fuso da empresa: `startOfLastDays`, em [Tenant.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/tenant/Tenant.java)
- Campos da resposta: [DashboardDtos.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/dashboard/DashboardDtos.java)
- Tela: [dashboard-view.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/dashboard/components/dashboard-view.tsx), [period-filter.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/dashboard/components/period-filter.tsx), [kpi-cards.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/dashboard/components/kpi-cards.tsx), [pipeline-charts.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/dashboard/components/pipeline-charts.tsx), [interest-chart.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/dashboard/components/interest-chart.tsx), [team-performance.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/dashboard/components/team-performance.tsx)
- Testes: [DashboardIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/DashboardIT.java) (período e equipe), [CrmIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/CrmIT.java) (indicadores da empresa), [AccessControlIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/AccessControlIT.java) (vendedor sem Desempenho da equipe, isolamento entre empresas)
