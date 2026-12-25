---
title: Funil e oportunidades
sidebar_position: 3
description: "Regras do funil de vendas: etapas, criação e movimentação de oportunidades, fechamento, visibilidade e exclusão."
---

# Funil e oportunidades

Oportunidade é uma venda em negociação com um lead, com título, valor e etapa. A tela Funil ("Funil de vendas") mostra as oportunidades em colunas, uma por etapa, e permite arrastá-las de uma etapa para outra.

## Etapas

Toda empresa nasce com o funil padrão, criado no cadastro da empresa:

| Ordem | Etapa | Tipo |
|---|---|---|
| 1 | Novo Lead | Em andamento (`OPEN`) |
| 2 | Contato Feito | Em andamento (`OPEN`) |
| 3 | Proposta/Diagnóstico | Em andamento (`OPEN`) |
| 4 | Fechado Ganho | Ganho (`WON`) |
| 5 | Fechado Perdido | Perdido (`LOST`) |

- Cada empresa tem as próprias etapas. Uma empresa não vê nem usa etapas de outra.
- As colunas aparecem nessa ordem.
- O tipo da etapa define o comportamento:
  - Em andamento (`OPEN`): a oportunidade está aberta e o valor dela conta como pipeline.
  - Ganho (`WON`): fechamento com venda. Ver [Ganhar e perder](#ganhar-e-perder).
  - Perdido (`LOST`): fechamento sem venda.
- Na tela, o tipo aparece só como a cor do marcador da coluna.
- Cada coluna mostra a quantidade de oportunidades e a soma dos valores delas.
- O topo da tela mostra quantas oportunidades estão em etapas Em andamento e a soma dos valores delas, como "41 oportunidades em aberto · R$ 1.195.800,00 em pipeline". Os dois números seguem os filtros, e nesse caso o texto termina com "(filtrado)".
- O menu "…" de cada coluna cria uma oportunidade naquela etapa e muda a ordem dos cards (ver [Mover entre etapas](#mover-entre-etapas)).
- O dashboard usa os mesmos tipos para contar pipeline, ganhos, perdas e taxa de conversão (ver [Dashboard](./dashboard.md)).

## Criar oportunidade

| Campo na tela | Obrigatório | Regras |
|---|---|---|
| Título | Sim | Até 160 caracteres. Espaços nas pontas são removidos. A tela exige pelo menos 2 caracteres. |
| Lead | Sim | Um lead que a pessoa vê (ver [Leads](./leads.md#responsável-e-visibilidade)). |
| Valor estimado (R$) | Sim | Maior ou igual a zero, com até 12 dígitos inteiros e 2 casas decimais. Na tela, deixar vazio grava 0. |
| Previsão de fechamento | Não | Uma data. Não há validação de passado ou futuro. |
| Etapa | Não | Sem etapa, a oportunidade entra na primeira etapa Em andamento (Novo Lead). Na tela, vem preenchida com a primeira coluna ou com a coluna em que se usou "Nova oportunidade nesta etapa". |
| Responsável | Não | Padrão: quem criou. Só o administrador escolhe outra pessoa, e só entre usuários ativos. |

- Um lead pode ter várias oportunidades ao mesmo tempo.
- A oportunidade pode ser criada já numa etapa fechada. Nesse caso, as regras de [Ganhar e perder](#ganhar-e-perder) valem no ato.
- Na edição, dá para trocar o lead da oportunidade por outro lead que a pessoa vê.
- Na edição, deixar o responsável vazio mantém o atual.
- Quem sai da equipe continua como responsável pelas oportunidades que tinha. No formulário, aparece como "Nome (fora da equipe)". Dá para editar a oportunidade sem trocar o responsável, mas quem saiu não pode ser escolhido para outra.
- O card mostra título, nome do lead, interesse do lead, valor, primeiro nome do responsável e há quantos dias a oportunidade mudou pela última vez ("hoje", "ontem", "há 12 dias").
  - Conta como mudança mover de etapa ou salvar alterações no formulário. Mudanças no lead não contam.
  - Os dias são de calendário, no horário de São Paulo.
  - Passar o mouse mostra o nome completo do responsável e a data e hora da última mudança.
- A previsão de fechamento só aparece no card depois de vencida, no selo "Previsão vencida: 16/12/2026". No próprio dia da previsão ainda não aparece. Uma oportunidade em etapa fechada nunca mostra o selo.
- A oportunidade não tem interesse próprio: o card mostra o interesse do lead. Se o interesse do lead mudar, o card muda junto (ver [Catálogo de serviços](./catalogo-de-servicos.md)).
- Follow-ups podem ser ligados a uma oportunidade (ver [Follow-ups](./follow-ups.md)).

## Mover entre etapas

- Para mover, arraste o card para outra coluna ou troque a Etapa no formulário da oportunidade.
- Uma oportunidade pode ir de qualquer etapa para qualquer outra, inclusive voltar ou pular etapas. O sistema não impõe ordem.
- Se a movimentação falhar, o card volta para a coluna de origem e a tela mostra o erro.
- Dentro de cada coluna, os cards aparecem dos mais recentes para os mais antigos, pela última mudança. O card movido vai para o topo da coluna.
- O menu "…" da coluna troca a ordem para Maior valor; os de mesmo valor ficam dos mais recentes para os mais antigos. A escolha vale só para aquela coluna e volta ao padrão quando a pessoa sai da tela.
- O sistema não guarda o histórico de movimentações (de qual etapa veio e quando).

O diagrama mostra o caminho esperado no funil padrão. Os demais movimentos também são permitidos.

```mermaid
stateDiagram-v2
    direction LR
    state "Novo Lead" as novo
    state "Contato Feito" as contato
    state "Proposta/Diagnóstico" as proposta
    state "Fechado Ganho" as ganho
    state "Fechado Perdido" as perdido
    [*] --> novo: nova oportunidade
    novo --> contato
    contato --> proposta
    proposta --> ganho: registra a data de fechamento e o lead vira Cliente
    proposta --> perdido: registra a data de fechamento
    ganho --> proposta: reabrir apaga a data de fechamento
    perdido --> proposta: reabrir apaga a data de fechamento
```

## Ganhar e perder

**Data de fechamento**

- Ao entrar numa etapa do tipo Ganho (`WON`) ou Perdido (`LOST`), a oportunidade recebe a data de fechamento (o momento da movimentação).
- Mover de uma etapa fechada para outra (de Ganho para Perdido, ou o contrário) mantém a data de fechamento original.
- Voltar para uma etapa Em andamento (`OPEN`) apaga a data de fechamento.
- A data de fechamento não aparece no quadro. Ela é usada em Clientes, como "cliente desde" (ver [Clientes e pós-venda](./clientes-e-pos-venda.md)).
- A previsão de fechamento é só informativa: quando a data passa, o card ganha o selo de previsão vencida, e nada mais muda.

**Ganhar**

- Quando a oportunidade fica numa etapa do tipo Ganho, o lead dela passa para o status Cliente (`CUSTOMER`) e aparece na tela Clientes.
- Isso acontece ao criar a oportunidade já em Ganho, ao movê-la para Ganho e ao salvar qualquer edição de uma oportunidade que está em Ganho.
- A mudança vale para qualquer status anterior do lead, inclusive Desqualificado.
- Quando a oportunidade entra em Ganho, arrastando o card ou pelo formulário, quem fez a mudança vê o aviso "Negócio ganho", com o título, o nome do lead e o valor. Editar uma oportunidade que já estava em Ganho não repete o aviso.
- Os administradores são avisados pelo sino, menos quem fez a mudança (ver [Notificações](./notificacoes.md)).

**Perder e reabrir**

- Perder não muda o status do lead.
- Reabrir, mover para Perdido ou excluir uma oportunidade ganha não tira o status Cliente do lead.
- Não há campo para o motivo da perda.

## Visibilidade e filtros

| Perfil | Oportunidades que vê |
|---|---|
| Administrador (`ADMIN_EMPRESA`) | Todas as da empresa. Pode filtrar por responsável ("Todos os consultores" ou uma pessoa). |
| Vendedor (`VENDEDOR`) | Só aquelas de que é responsável. |
| Atendente (`ATENDENTE`) | Só aquelas de que é responsável. |

- A visibilidade segue o responsável **da oportunidade**, não o do lead.
- O responsável da oportunidade e o do lead são independentes: trocar um não muda o outro.
- Uma oportunidade que a pessoa não vê é tratada como inexistente: abrir, editar, mover ou excluir responde "não encontrada".
- Quem vê a oportunidade pode editá-la, movê-la e excluí-la.
- O filtro por interesse está disponível para todos os perfis e mostra só os cards cujo lead tem aquele interesse. O resumo do topo acompanha o filtro.
- Para vendedor e atendente não existe filtro por responsável. Se ele for enviado pela API, é ignorado.
- O quadro mostra todas as oportunidades visíveis de uma vez, inclusive as fechadas há muito tempo. Não há paginação nem filtro por período.

## Exclusão

- A exclusão é feita pelo botão Excluir no formulário da oportunidade, com confirmação.
- A exclusão é definitiva: não há lixeira nem como desfazer.
- Os follow-ups ligados à oportunidade também são excluídos. A confirmação da tela não avisa isso.
- O lead não é afetado, nem o status dele.
- Excluir um lead exclui todas as oportunidades dele (ver [Leads](./leads.md#exclusão)).

## Quem pode fazer o quê

| Ação | Administrador | Vendedor | Atendente |
|---|---|---|---|
| Ver o funil | Toda a empresa | Só as próprias oportunidades | Só as próprias oportunidades |
| Criar oportunidade | Para qualquer lead da empresa | Para leads que vê | Para leads que vê |
| Escolher o responsável | Qualquer usuário ativo | Só a si mesmo | Só a si mesmo |
| Editar, mover e excluir | Todas | As próprias | As próprias |
| Filtrar por responsável | Sim | Não | Não |
| Criar, renomear, reordenar ou excluir etapas | Não | Não | Não |

Se um vendedor ou atendente tentar, pela API, atribuir uma oportunidade a outra pessoa, o sistema recusa com a mensagem "Apenas o administrador pode atribuir oportunidades a outros usuários". Com a assinatura da empresa inativa, o funil fica bloqueado para todos os perfis (ver [Assinatura e cobrança](./assinatura-e-cobranca.md)). Os perfis estão descritos em [Equipe, perfis e acesso](./equipe-perfis-e-acesso.md).

## Limitações atuais

- As etapas são fixas: não dá para criar, renomear, reordenar nem excluir etapas. Todas as empresas usam o funil padrão.
- Há um único funil por empresa.
- Não há campo para o motivo da perda.
- Não há histórico de movimentações entre etapas.
- Não dá para ordenar os cards manualmente dentro de uma coluna, e a ordem escolhida no menu não fica salva.
- O quadro carrega todas as oportunidades de uma vez, sem paginação nem filtro por período. As colunas Fechado Ganho e Fechado Perdido só crescem.
- A data de fechamento não aparece na tela do funil.
- A previsão de fechamento vencida só aparece no card: não gera notificação nem lembrete.
- O status Cliente do lead não volta atrás quando a oportunidade ganha é reaberta, perdida ou excluída.
- Desativar um usuário não transfere as oportunidades dele.
- O filtro por responsável só lista quem está na equipe. Não dá para filtrar as oportunidades de quem saiu.

## A confirmar

- **Status Cliente permanente**: decidir se o lead deve deixar de ser Cliente quando a única oportunidade ganha é reaberta, perdida ou excluída.
- **Responsável da oportunidade diferente do responsável do lead**: o administrador pode deixar um vendedor responsável pela oportunidade de um lead de outro vendedor. Esse vendedor vê o card, com o nome do lead, mas não consegue abrir o lead. Decidir se os responsáveis devem ficar alinhados.
- **Oportunidade de lead sem responsável**: um vendedor pode criar uma oportunidade para um lead sem responsável, e o lead continua sem responsável (visível para toda a equipe). Decidir se criar a oportunidade deve atribuir o lead a quem a criou.
- **Exclusão de follow-ups junto com a oportunidade**: decidir se é o comportamento desejado e, se for, avisar na confirmação da tela.

## Onde está no código

- [DealService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/deal/DealService.java): criação, edição, movimentação, visibilidade, exclusão e lead virando Cliente (`markCustomerIfWon`).
- [Deal.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/deal/Deal.java): regra da data de fechamento (`moveTo`).
- [DealDtos.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/deal/DealDtos.java): validações dos campos.
- [DealRepository.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/deal/DealRepository.java): consulta do quadro e ordenação.
- [PipelineService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/pipeline/PipelineService.java): funil padrão e primeira etapa aberta.
- [PipelineStage.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/pipeline/PipelineStage.java), [StageType.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/pipeline/StageType.java): etapas e tipos.
- [AuthService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/auth/AuthService.java): cadastro da empresa, que cria o funil padrão.
- [V1__schema_inicial.sql](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V1__schema_inicial.sql): tabelas `pipeline_stages` e `deals` e exclusões em cascata.
- [pipeline-board.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/pipeline/components/pipeline-board.tsx), [pipeline-column.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/pipeline/components/pipeline-column.tsx), [deal-card.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/pipeline/components/deal-card.tsx), [deal-form-dialog.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/pipeline/components/deal-form-dialog.tsx), [schemas.ts](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/pipeline/schemas.ts): quadro, coluna, card, formulário e validações da tela.
- Testes: [CrmIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/CrmIT.java), [AccessControlIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/AccessControlIT.java), [CustomerIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/CustomerIT.java).
