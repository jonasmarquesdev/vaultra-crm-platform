---
title: Follow-ups
sidebar_position: 5
description: Regras das tarefas e lembretes com data e hora, incluindo atribuição, prazos, filtros, recorrência e visibilidade por perfil.
---

# Follow-ups

Um follow-up é uma tarefa ou lembrete com data e hora, atribuído a um membro da equipe e, se quiser, vinculado a um lead e/ou a uma oportunidade. No pós-venda, os follow-ups são as tarefas de acompanhamento do cliente (revisão, renovação, check-in) e podem se repetir.

## Campos e validações

| Campo na tela | Obrigatório | Regra |
|---|---|---|
| Título | sim | Até 160 caracteres. Espaços nas pontas são removidos. A tela pede no mínimo 2 caracteres; a API só exige que não fique em branco. |
| Data e hora | sim | Qualquer data, inclusive no passado. Uma tarefa com prazo já vencido nasce atrasada. A tela sugere a próxima hora cheia. |
| Responsável | não | Se ficar vazio ("Eu mesmo"), o responsável é quem criou. Só o administrador vê esse campo. |
| Tipo | não | Vazio vira Follow-up (`FOLLOW_UP`). |
| Repetição | não | Vazio vira Não se repete (`NONE`). |
| Lead (opcional) | não | Lead da empresa que o usuário consegue ver. |
| Descrição | não | Até 5.000 caracteres. Texto só com espaços é gravado como vazio. |

- Todo follow-up nasce pendente (`PENDING`).
- A edição substitui título, descrição, prazo, tipo, repetição e vínculos pelo que foi enviado. Na API, tipo e repetição omitidos voltam ao padrão e vínculos omitidos são removidos.
- O responsável é a exceção: na edição pela API, omiti-lo mantém o atual. A tela sempre envia o responsável atual.
- Uma tarefa concluída pode ser editada e continua concluída.

## Atribuição

- O responsável padrão é quem cria a tarefa.
- Só o administrador pode atribuir uma tarefa a outra pessoa, na criação ou na edição.
- Vendedor ou atendente que tenta atribuir a outra pessoa recebe o erro "Apenas o administrador pode criar follow-ups para outros usuários" (`FORBIDDEN_ASSIGNMENT`).
- O responsável precisa ser um membro **ativo** da mesma empresa. Caso contrário, a API responde "Responsável não encontrado(a)".
- A exceção é a tarefa que já era de quem saiu da equipe: dá para editá-la sem trocar o responsável, que aparece no formulário como "Nome (fora da equipe)".
- O administrador pode atribuir uma tarefa a um membro mesmo que o lead vinculado pertença a outra pessoa. Veja [A confirmar](#a-confirmar).

## Vínculo com lead e oportunidade

- O vínculo é opcional. A tarefa pode apontar para um lead, para uma oportunidade, para os dois ou para nenhum.
- Quando a tarefa aponta para uma oportunidade, o lead da tarefa passa a ser o lead da oportunidade. Um lead informado junto é ignorado.
- O lead precisa estar visível para o usuário: o administrador vê qualquer lead da empresa; vendedor e atendente veem os próprios e os sem responsável. Regras do lead em [Leads](./leads.md).
- A oportunidade precisa estar visível para o usuário: o administrador vê qualquer uma; vendedor e atendente, só as próprias. Regras em [Funil e oportunidades](./funil-e-oportunidades.md).
- Lead ou oportunidade de outra empresa, ou invisível para o usuário, dá "não encontrado".
- Na edição, deixar o lead vazio remove o vínculo.
- Na tela, o formulário só tem o campo Lead. O vínculo com a oportunidade é mantido na edição enquanto o lead não mudar; trocar o lead remove o vínculo com a oportunidade.
- Excluir o lead exclui os follow-ups vinculados a ele.
- Excluir a oportunidade exclui os follow-ups vinculados a ela, mesmo os que também apontam para o lead. Veja [A confirmar](#a-confirmar).

## Tipos

| Tipo na tela | Valor | Uso |
|---|---|---|
| Follow-up | `FOLLOW_UP` | Padrão. Tarefa comercial comum. |
| Revisão periódica | `REVIEW` | Revisão da carteira ou do planejamento do cliente. Padrão das tarefas criadas pela ficha do cliente. |
| Renovação | `RENEWAL` | Renovação de contrato, seguro, consórcio etc. |
| Check-in | `CHECK_IN` | Contato de relacionamento, sem pauta comercial. |

- O tipo só classifica a tarefa. Nenhuma regra de prazo, filtro ou visibilidade muda conforme o tipo.
- Nas listas, o tipo aparece como etiqueta quando é diferente de Follow-up.

## Prazos e situação

- Pendente (`PENDING`): a tarefa ainda não foi concluída.
- Concluído (`DONE`): a tarefa foi concluída. A data de conclusão é o momento em que alguém clicou em concluir.
- Um follow-up está **atrasado** quando está pendente e o prazo é anterior a agora. A tela mostra a etiqueta "Atrasado".
- Uma tarefa concluída nunca está atrasada.

### Contador no menu

- O item Follow-ups do menu mostra quantas tarefas atrasadas o usuário vê: o administrador, as da empresa inteira; vendedor e atendente, só as próprias. É o mesmo número da aba Atrasados sem filtro de responsável.
- O contador some quando não há atraso e mostra "99+" acima de 99. Com o menu recolhido, vira um ponto sobre o ícone.
- Ele muda na hora quando alguém da empresa cria, altera, conclui, reabre ou exclui uma tarefa. Uma tarefa que acabou de vencer entra na conta em até 1 minuto.

### Aviso no prazo

- Quando o horário da tarefa chega e ela ainda está pendente, o responsável recebe uma notificação no sino. Com o CRM aberto, aparece também um aviso rápido.
- Cada prazo avisa uma vez. Reagendar a tarefa faz avisar de novo no novo horário.
- Se o responsável estiver desativado, quem recebe são os administradores. As demais regras estão em [Notificações](./notificacoes.md).

## Filtros

A tela Follow-ups abre na aba Hoje. A aba escolhida fica no endereço da página (ex.: `?filter=OVERDUE`), então dá para salvar ou enviar o link.

| Aba na tela | Valor | O que entra | Ordem |
|---|---|---|---|
| Hoje | `TODAY` | Pendentes com prazo entre 00:00 de hoje e 00:00 de amanhã, no fuso da empresa | Prazo mais próximo primeiro |
| Atrasados | `OVERDUE` | Pendentes com prazo antes de agora, de qualquer dia | Prazo mais antigo primeiro |
| Próximos | `UPCOMING` | Pendentes com prazo a partir de agora, sem data limite | Prazo mais próximo primeiro |
| (sem aba) | `PENDING` | Todos os pendentes. É o filtro padrão da API quando nenhum é informado | Prazo mais próximo primeiro |
| Concluídos | `DONE` | Todos os concluídos | Conclusão mais recente primeiro |
| (sem aba) | `ALL` | Todos, pendentes e concluídos. Usado na aba Tarefas da ficha do cliente | Prazo mais próximo primeiro |

- As abas se sobrepõem. Uma tarefa de hoje cujo horário já passou aparece em Hoje **e** em Atrasados. Uma tarefa de hoje com horário ainda por vir aparece em Hoje **e** em Próximos.
- Todos os filtros também aceitam o lead (só tarefas daquele lead). O administrador ainda pode filtrar por responsável ("Toda a equipe" por padrão), inclusive por quem saiu da equipe.

### Fuso horário

- "Hoje" e o cálculo da próxima ocorrência usam o fuso horário da empresa.
- O fuso é definido no cadastro da empresa (padrão `America/Sao_Paulo`). Não há tela para alterá-lo.
- Atrasados e Próximos comparam com o instante atual e não dependem do fuso.

## Recorrência

| Repetição na tela | Valor | Período |
|---|---|---|
| Não se repete | `NONE` | Sem repetição |
| Todo mês | `MONTHLY` | 1 mês |
| A cada 3 meses | `QUARTERLY` | 3 meses |
| A cada 6 meses | `SEMIANNUAL` | 6 meses |
| Todo ano | `ANNUAL` | 12 meses |

- A próxima ocorrência só é criada quando uma tarefa recorrente é **concluída**. Nada é gerado com antecedência.
- A próxima ocorrência copia título, descrição, tipo, repetição, responsável, lead e oportunidade. Ela nasce pendente e guarda a referência da tarefa que a originou.
- Cada tarefa gera no máximo uma próxima ocorrência. Concluir, reabrir e concluir de novo não cria uma segunda.
- Reabrir uma tarefa não apaga a próxima ocorrência já criada. Depois de reabrir, ficam duas tarefas pendentes: a reaberta e a próxima.
- Se a próxima ocorrência for excluída, concluir de novo a tarefa original (depois de reabri-la) gera outra.
- Mudar a repetição de uma tarefa já concluída não gera nada. A geração só acontece no momento de concluir.

### Prazo da próxima ocorrência

1. O sistema soma o período ao prazo atual, no fuso da empresa, mantendo dia e horário.
2. Se o resultado ainda estiver no passado (tarefa concluída com muito atraso), conta a partir de hoje: data de hoje, mesmo horário do prazo original, mais o período.
3. Se o dia não existir no mês de destino (ex.: dia 31), usa o último dia do mês. As ocorrências seguintes partem dessa nova data.

Exemplos com Todo mês:

| Prazo atual | Concluída em | Próximo prazo |
|---|---|---|
| 10/01 09:00 | 05/01 (antes do prazo) | 10/02 09:00 |
| 10/01 09:00 | 20/01 (10 dias de atraso) | 10/02 09:00 |
| 10/01 09:00 | 15/03 (mais de um período de atraso) | 15/04 09:00 |
| 31/01 09:00 | 31/01 | 28/02 09:00 (29/02 em ano bissexto); a seguinte cai em 28/03 |

### Ciclo de vida de uma tarefa recorrente

```mermaid
flowchart TD
    A["Tarefa recorrente pendente"] -->|Concluir| B["Tarefa concluída"]
    B --> C{"Ela já gerou uma próxima ocorrência?"}
    C -->|Não| D["Cria a próxima ocorrência pendente com o novo prazo"]
    C -->|Sim| E["Nada é criado"]
    B -->|Reabrir| F["Volta a pendente; a próxima ocorrência continua existindo"]
    F -->|Concluir de novo| B
```

## Concluir, reabrir e excluir

- Concluir marca a tarefa como concluída e registra a data de conclusão. Em tarefa recorrente, a tela avisa "Tarefa concluída. Próxima ocorrência agendada".
- Reabrir volta a tarefa para pendente e apaga a data de conclusão. O prazo não muda; se já passou, ela volta atrasada.
- Excluir apaga a tarefa de vez, depois de confirmação. Não há lixeira.
- Excluir uma tarefa que já gerou a próxima ocorrência não apaga a próxima.
- Na tela Follow-ups, excluir fica no menu de ações da linha. A aba Tarefas da ficha do cliente não tem exclusão.
- Toda criação, edição, conclusão, reabertura ou exclusão avisa as telas abertas da empresa. O contador do menu e a tela [Clientes](./clientes-e-pos-venda.md) se atualizam sozinhos; a tela Follow-ups, não.

## Quem pode fazer o quê

Vendedor e atendente seguem as mesmas regras. Perfis em [Equipe, perfis e acesso](./equipe-perfis-e-acesso.md).

| Ação | Administrador | Vendedor / Atendente |
|---|---|---|
| Ver follow-ups | Todos da empresa, com filtro por responsável | Só os atribuídos a si, inclusive nos leads próprios |
| Criar para si | Sim | Sim |
| Atribuir a outro membro | Sim, a qualquer membro ativo | Não |
| Vincular a um lead | Qualquer lead da empresa | Leads próprios ou sem responsável |
| Vincular a uma oportunidade | Qualquer oportunidade | Só as próprias |
| Editar, concluir, reabrir, excluir | Qualquer follow-up | Só os atribuídos a si |

- Para vendedor e atendente, um follow-up atribuído a outra pessoa se comporta como inexistente ("não encontrado").

## Limitações atuais

- O aviso sai no horário da tarefa. Não há lembrete antecipado, e-mail nem push.
- A tela não tem abas para Pendentes (`PENDING`) e Todos (`ALL`); esses filtros só existem na API (Todos é usado na ficha do cliente).
- Não há filtro por tipo.
- A lista não é paginada: cada filtro devolve todos os registros, inclusive Concluídos.
- Pela tela não dá para vincular uma tarefa a uma oportunidade; só a API faz isso.
- A tela Follow-ups não se atualiza sozinha quando outra pessoa altera uma tarefa.
- Tarefas de um membro desativado continuam atribuídas a ele, e a próxima ocorrência de uma recorrente também vai para ele.
- A recorrência é só por meses (1, 3, 6 ou 12). Não há semanal, diária nem data de término.

## A confirmar

- **Abas sobrepostas.** Uma tarefa de hoje com horário vencido aparece em Hoje e em Atrasados (e o mesmo vale para os indicadores do [Dashboard](./dashboard.md)). Confirmar se é o comportamento desejado.
- **Reabrir uma recorrente.** Reabrir não desfaz a próxima ocorrência, e ficam duas pendentes. Confirmar se a próxima deveria ser removida ou se o aviso deveria mudar.
- **Tarefa atribuída a quem não vê o lead.** O administrador pode atribuir a um vendedor uma tarefa vinculada a um lead ou a uma oportunidade que esse vendedor não enxerga. O vendedor vê a tarefa e o nome do lead, consegue concluir, reabrir e excluir, mas não consegue salvar uma edição: o vínculo é validado de novo com a visibilidade dele e a API responde "não encontrado".
- **Excluir oportunidade apaga as tarefas dela.** Os follow-ups vinculados a uma oportunidade são excluídos junto com ela, mesmo quando também apontam para o lead.
- **Fusos diferentes.** O backend usa o fuso da empresa; a tela mostra datas sempre no horário de `America/Sao_Paulo`; o campo Data e hora do formulário usa o fuso do navegador. Para quem está fora do horário de Brasília, o horário digitado e o exibido podem não bater.

## Onde está no código

- Regras de criação, atribuição, filtros e conclusão: [FollowUpService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/followup/FollowUpService.java)
- Entidade, conclusão, reabertura e próxima ocorrência: [FollowUp.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/followup/FollowUp.java)
- Aviso no prazo: [FollowUpReminders.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/followup/FollowUpReminders.java)
- Cálculo do próximo prazo: [Recurrence.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/followup/Recurrence.java)
- Tipos: [FollowUpKind.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/followup/FollowUpKind.java)
- Filtros, validações e resposta (inclui o cálculo de atrasado): [FollowUpDtos.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/followup/FollowUpDtos.java)
- Endpoints `GET/POST /api/follow-ups`, `PUT/DELETE /api/follow-ups/{id}`, `PATCH .../complete` e `PATCH .../reopen`: [FollowUpController.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/followup/FollowUpController.java)
- Contador do menu: [NavigationController.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/navigation/NavigationController.java) (`GET /api/navigation/counts`) e [app-sidebar.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/shell/components/app-sidebar.tsx)
- Critérios de consulta: [FollowUpSpecifications.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/followup/FollowUpSpecifications.java)
- Tipo, repetição e índice que impede duas próximas ocorrências: [V4__pos_venda.sql](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V4__pos_venda.sql)
- Tela: [follow-ups-view.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/follow-ups/components/follow-ups-view.tsx), [follow-up-form-dialog.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/follow-ups/components/follow-up-form-dialog.tsx), [schemas.ts](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/follow-ups/schemas.ts)
- Testes: [CrmIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/CrmIT.java) (filtros no fuso da empresa, vínculo com oportunidade), [CustomerIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/CustomerIT.java) (recorrência gerada uma vez só), [NavigationIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/NavigationIT.java) (contador do menu)
