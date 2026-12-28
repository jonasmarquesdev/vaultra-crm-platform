---
title: Dashboard
sidebar_position: 7
description: Definição exata de cada indicador do dashboard, escopo por perfil, filtro por interesse, desempenho da equipe e quebra por interesse.
---

# Dashboard

O dashboard é a tela de entrada depois do login. Ele resume leads, oportunidades e follow-ups. O administrador vê a empresa inteira e o desempenho de cada membro; vendedor e atendente veem só os próprios números.

## Indicadores

Os cinco cartões do topo:

| Cartão na tela | Número principal | Texto abaixo |
|---|---|---|
| Leads | Quantidade de leads, de qualquer status (inclusive Cliente e Desqualificado). | "N novos em 30 dias": leads cadastrados entre agora menos 30 × 24 horas e agora. |
| Valor em pipeline | Soma do valor das oportunidades que estão em etapas do tipo Em andamento (`OPEN`). | "N oportunidades em aberto": quantidade dessas oportunidades. |
| Ganhos | Soma do valor das oportunidades que estão em etapas do tipo Ganho (`WON`). | "N negócios fechados": quantidade dessas oportunidades. |
| Taxa de conversão | Ganhas ÷ (ganhas + perdidas), contando oportunidades (não valores). Zero quando nenhuma foi encerrada. | "N ganhos × M perdidos". Uma barra ao lado do número mostra a mesma proporção. |
| Follow-ups hoje | Follow-ups pendentes com prazo entre 00:00 de hoje e 00:00 de amanhã, no fuso da empresa. | "N atrasados": follow-ups pendentes com prazo antes de agora, de qualquer dia. O texto fica em destaque quando N é maior que zero; com zero, mostra "Nenhum atrasado". |

Fórmula da conversão:

```
Taxa de conversão = oportunidades em etapas Ganho ÷ (oportunidades em etapas Ganho + oportunidades em etapas Perdido)
```

- Etapas do tipo Perdido têm o valor `LOST`. Tipos de etapa em [Funil e oportunidades](./funil-e-oportunidades.md).
- Todos os números de oportunidade usam a etapa **atual**. Uma oportunidade que sai de Ganho deixa de contar como ganha.
- Fora "novos em 30 dias" e os follow-ups, não há janela de tempo: Leads, Valor em pipeline, Ganhos e Taxa de conversão consideram todo o histórico da empresa.
- "Follow-ups hoje" e "atrasados" se sobrepõem: uma tarefa de hoje com horário já vencido conta nos dois. As mesmas regras valem para as abas Hoje e Atrasados de [Follow-ups](./follow-ups.md).

## Gráficos

Abaixo dos cartões, a tela segue esta ordem. Em telas largas, Leads por interesse e Desempenho da equipe ficam lado a lado. Para quem não é administrador, Leads por interesse ocupa a largura toda.

| Gráfico na tela | O que mostra |
|---|---|
| Leads por interesse | Ver [Quebra por interesse](#quebra-por-interesse). |
| Desempenho da equipe | Só para o administrador. Ver [Desempenho por membro](#desempenho-por-membro). |
| Oportunidades por etapa | Uma barra por etapa do funil, na ordem do funil, com a quantidade de oportunidades que estão nela agora. Etapas vazias aparecem com zero. |
| Valor por etapa | Uma barra por etapa, com a soma do valor das oportunidades que estão nela. |
| Resultado dos fechamentos | Ganhas × perdidas, com a taxa de conversão no centro. Sem nenhuma encerrada, mostra "Nenhuma oportunidade encerrada ainda.". |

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

- O título da tela muda: "Visão geral comercial da empresa" para o administrador e "Seus indicadores comerciais" para os demais.
- Vendedor e atendente têm as mesmas regras.

## Filtro por interesse

- O seletor "Todos os interesses" lista todos os itens do catálogo, inclusive os desativados (marcados como "(desativado)"). Catálogo em [Catálogo de serviços](./catalogo-de-servicos.md).
- O filtro usa o interesse **atual** do lead.
- Com um interesse escolhido:

| Parte do dashboard | Efeito |
|---|---|
| Leads e novos leads | Só leads com esse interesse. |
| Oportunidades (cartões e gráficos por etapa) | Só oportunidades cujo lead tem esse interesse. |
| Follow-ups hoje e atrasados | Só follow-ups vinculados a um lead com esse interesse. Follow-ups sem lead deixam de contar. |
| Desempenho da equipe | Cada coluna passa a usar as mesmas restrições acima. |
| Leads por interesse | **Não muda.** O gráfico é a comparação entre interesses. |

- A descrição da tela passa a terminar em "filtrados por interesse".

## Desempenho por membro

Tabela "Desempenho da equipe", visível só para o administrador.

- Lista todos os membros **ativos** da empresa, de qualquer perfil (inclusive administradores), em ordem alfabética.
- Membros desativados não aparecem, mas os registros deles continuam contando nos cartões da empresa.

| Coluna na tela | Definição |
|---|---|
| Membro | Nome e perfil. |
| Leads | Leads em que o membro é o responsável. |
| Em aberto | Oportunidades do membro em etapas do tipo Em andamento. |
| Ganhos | Oportunidades do membro em etapas do tipo Ganho. |
| Valor ganho | Soma do valor dessas oportunidades ganhas. |
| Follow-ups | Follow-ups pendentes atribuídos ao membro, de qualquer data. O "N atrasados" abaixo mostra quantos têm prazo antes de agora. |

- Leads sem responsável não aparecem em nenhuma linha. Por isso, a soma da coluna Leads pode ser menor que o cartão Leads.

## Quebra por interesse

Gráfico "Leads por interesse", com uma barra por item. No fim dela aparecem os leads e as vendas ganhas daquele interesse ("52 · 6 ganhas"). Passar o mouse mostra também o valor ganho.

- Leads: quantidade de leads com aquele interesse atual.
- Vendas ganhas: quantidade e soma do valor das oportunidades em etapas do tipo Ganho cujo lead tem aquele interesse atual.
- Ordem: a mesma do catálogo.
- Itens ativos aparecem sempre, mesmo zerados (mostra o que ninguém procura).
- Itens desativados só aparecem se tiverem leads ou vendas ganhas, com "(desativado)" no nome.
- A linha "Sem interesse" (leads sem interesse informado) só aparece se tiver leads ou vendas ganhas, e fica por último.
- Sem nenhum dado, o gráfico mostra "Nenhum lead com interesse informado ainda.".
- O filtro por interesse não afeta este gráfico. O escopo por perfil, sim.

## Fuso horário e atualização

- "Follow-ups hoje" usa o dia no fuso horário da empresa. O fuso é definido no cadastro da empresa (padrão `America/Sao_Paulo`) e não há tela para alterá-lo.
- "Novos em 30 dias" e "atrasados" comparam com o instante atual e não dependem do fuso.
- A tela recarrega os números sozinha a cada 60 segundos. O botão "Atualizar" recarrega na hora.

## Quem pode fazer o quê

| Ação | Administrador | Vendedor / Atendente |
|---|---|---|
| Ver o dashboard | Sim, da empresa inteira | Sim, com os próprios números (ver [Escopo por perfil](#escopo-por-perfil)) |
| Filtrar por interesse | Sim | Sim |
| Ver Desempenho da equipe | Sim | Não |

## Limitações atuais

- Não há filtro de período. Não dá para ver os ganhos do mês ou a conversão de um trimestre.
- Não há filtro por membro nos cartões; o administrador compara membros só pela tabela Desempenho da equipe.
- Não há filtro para leads "Sem interesse"; eles aparecem apenas no gráfico Leads por interesse.
- Os números usam a etapa e o interesse atuais. O dashboard não usa a data de fechamento das oportunidades nem guarda mudanças de interesse, então não mostra evolução no tempo.
- A taxa de conversão conta oportunidades, não valores, e não distingue o motivo da perda.
- Não há exportação dos números.

## A confirmar

- **Leads do vendedor incluem os sem responsável.** O cartão Leads (e o gráfico Leads por interesse) de vendedor e atendente soma os leads deles e os sem responsável, enquanto as oportunidades contam só as próprias. Já registrado no item 6 de [Pendências](../pendencias.md).
- **Follow-ups hoje e atrasados se sobrepõem.** Uma tarefa de hoje com horário vencido conta nos dois números. Ver também [Follow-ups](./follow-ups.md#a-confirmar).

## Onde está no código

- Consultas de todos os indicadores, escopo por perfil e filtro por interesse: [DashboardService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/dashboard/DashboardService.java)
- Endpoint `GET /api/dashboard?interestId=...`: [DashboardController.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/dashboard/DashboardController.java)
- Campos da resposta: [DashboardDtos.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/dashboard/DashboardDtos.java)
- Tela: [dashboard-view.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/dashboard/components/dashboard-view.tsx), [kpi-cards.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/dashboard/components/kpi-cards.tsx), [pipeline-charts.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/dashboard/components/pipeline-charts.tsx), [interest-chart.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/dashboard/components/interest-chart.tsx), [team-performance.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/dashboard/components/team-performance.tsx)
- Testes: [CrmIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/CrmIT.java) (indicadores da empresa), [AccessControlIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/AccessControlIT.java) (vendedor sem Desempenho da equipe, isolamento entre empresas)
