---
title: Clientes e pós-venda
sidebar_position: 6
description: Quem é cliente, como a lista e os indicadores de retenção são calculados, e as regras do histórico de interações.
---

# Clientes e pós-venda

A tela Clientes acompanha quem já fechou negócio: há quanto tempo a equipe não fala com cada cliente, quais tarefas de acompanhamento estão vencendo e o histórico de relacionamento. Ela serve para evitar que clientes fiquem esquecidos depois da venda.

## O que é um cliente

- Cliente é um **lead** que atende a pelo menos uma destas condições:
  - tem status Cliente (`CUSTOMER`); ou
  - tem ao menos uma oportunidade numa etapa do tipo Ganho (`WON`).
- Não existe cadastro separado de cliente. Nome, telefone, e-mail, profissão, cidade, responsável, interesse e demais dados são os do lead. "Editar cadastro" abre o lead. Regras do lead em [Leads](./leads.md).
- Como uma oportunidade ganha transforma o lead em cliente está em [Funil e oportunidades](./funil-e-oportunidades.md).
- Um lead marcado como Cliente sem nenhuma oportunidade ganha também aparece na lista, sem data de "Cliente desde".

## Dados de cada cliente

| Coluna na tela | Definição |
|---|---|
| Cliente | Nome do lead, com interesse e tipo de cliente (Pessoa física ou Pessoa jurídica) abaixo, quando informados. O avatar traz as iniciais. |
| Responsável | Avatar e nome do responsável pelo lead, ou "Sem responsável". |
| Cliente desde | Data de fechamento da **primeira** oportunidade ganha do lead. Se essa oportunidade não tiver data de fechamento, vale a data da última alteração dela. Vazio ("—") quando o cliente não tem oportunidade ganha. |
| Último contato | Ver [Último contato e dias sem contato](#último-contato-e-dias-sem-contato). |
| Próxima tarefa | Follow-up pendente do cliente com o prazo mais antigo (pode estar atrasado; nesse caso aparece destacado). Mostra título, prazo, tipo (se não for Follow-up) e "+N" quando há outras pendentes. "Nenhuma" quando não há. |
| Valor ganho | Soma dos valores de **todas** as oportunidades do lead em etapas do tipo Ganho, de qualquer responsável. Zero quando não há. |

- Tarefas do cliente são os follow-ups vinculados ao lead dele. Regras em [Follow-ups](./follow-ups.md).
- Para vendedor e atendente, Próxima tarefa e a contagem "+N" consideram só as tarefas atribuídas a eles.

### Último contato e dias sem contato

- **Último contato** é a data mais recente entre:
  - a data ("Quando") da última interação registrada no histórico do cliente;
  - a última mensagem, recebida ou enviada, de qualquer conversa do WhatsApp vinculada ao lead;
  - a data de "Cliente desde" (o fechamento conta como contato).
- A lista de leads mostra o último contato com o mesmo cálculo (ver [Leads](./leads.md#último-contato)).
- Se nada disso existir, a tela mostra "Nenhum contato registrado" e os dias sem contato passam a contar a partir do cadastro do lead.
- **Dias sem contato** = períodos completos de 24 horas entre o último contato (ou o cadastro) e agora. Não são dias do calendário: um contato às 23h de ontem ainda aparece como "Hoje" às 8h.
- A tela mostra "Hoje" para 0 dias, "Ontem" para 1 dia e "Há N dias" a partir de 2.
- O valor fica destacado quando os dias sem contato são iguais ou maiores que o limite de inatividade em uso (o escolhido no filtro, ou 60 dias).
- Concluir uma tarefa de acompanhamento (inclusive um Check-in) **não** conta como contato. Editar o cadastro do lead também não.

## Lista de clientes

### Filtros

| Filtro na tela | Regra |
|---|---|
| Buscar por nome, e-mail ou telefone | Nome ou e-mail contém o texto, sem diferenciar maiúsculas e minúsculas. Se o texto tiver dígitos, também entra quem tem esses dígitos no telefone. |
| Interesse | Interesse atual do lead igual ao escolhido. "Todos os interesses" não filtra. Itens desativados do catálogo aparecem como "(desativado)". Catálogo em [Catálogo de serviços](./catalogo-de-servicos.md). |
| Tempo sem contato | "Qualquer último contato" não filtra. "Sem contato há +N dias" (30, 60, 90 ou 180) mostra quem tem último contato (ou cadastro, se nunca houve contato) há mais de N × 24 horas. A API aceita de 1 a 3.650 dias. |

### Ordenação

| Opção na tela | Valor | Regra |
|---|---|---|
| Sem contato há mais tempo | `LAST_CONTACT` | Padrão. Último contato (ou cadastro) mais antigo primeiro; empate por nome. |
| Próxima tarefa | `NEXT_TASK` | Próxima tarefa com prazo mais antigo primeiro (atrasadas no topo); clientes sem tarefa pendente no fim. |
| Clientes mais recentes | `CUSTOMER_SINCE` | "Cliente desde" mais recente primeiro; clientes sem essa data no fim. |
| Nome (A–Z) | `NAME` | Ordem alfabética, sem diferenciar maiúsculas e minúsculas. |

- A lista tem 20 clientes por página. A API aceita até 100 por página.

## Indicadores de retenção

Os quatro cartões e a lista "Próximos prazos" ficam no topo da tela.

| Cartão na tela | Definição |
|---|---|
| Clientes | Total de clientes visíveis para o usuário. |
| Sem contato há +N dias | Clientes cujo último contato (ou cadastro, se nunca houve contato) é anterior a agora menos N × 24 horas. N é o limite escolhido no filtro Tempo sem contato, ou 60 quando o filtro está em "Qualquer último contato". O texto abaixo mostra o percentual da base, sem casa decimal: sem contato ÷ total de clientes. Quando há algum cliente, mas menos de 0,5%, mostra "menos de 1%". |
| Tarefas atrasadas | Follow-ups pendentes vinculados a clientes, com prazo antes de agora. |
| Vencem em 30 dias | Follow-ups pendentes vinculados a clientes, com prazo entre agora e agora + 30 × 24 horas. A API aceita de 1 a 3.650 dias; a tela usa sempre 30. |

- Os cartões **não** seguem a busca nem o filtro de interesse. Só o limite de dias sem contato muda com o filtro Tempo sem contato.
- Só entram tarefas vinculadas a um cliente. Follow-ups sem lead ou de leads que ainda não são clientes ficam de fora.
- Para vendedor e atendente, Tarefas atrasadas, Vencem em 30 dias e Próximos prazos contam só as tarefas atribuídas a eles.
- O link "ver clientes" do cartão Sem contato aplica esse limite no filtro da lista e ordena por Sem contato há mais tempo.

### Próximos prazos

- Lista até 10 follow-ups pendentes de clientes com prazo antes de agora + 30 dias. Inclui todos os atrasados, de qualquer data.
- Ordem: prazo mais antigo primeiro, então os atrasados aparecem no topo com a etiqueta "Atrasada".
- Cada item mostra título, cliente, tipo (se não for Follow-up) e, para o administrador, o responsável. Clicar abre a ficha do cliente.
- Quando há mais tarefas do que as 10 exibidas, a tela indica que mostra só as primeiras e aponta para a tela Follow-ups.

## Ficha do cliente

Clicar no nome abre a ficha, com os dados do lead, os botões "Abrir conversa" (WhatsApp, ver [Atendimento pelo WhatsApp](./atendimento-whatsapp.md)) e "Editar cadastro", e duas abas: Histórico e Tarefas. A profissão (ou o ramo, para pessoa jurídica) e a cidade aparecem quando informadas. O telefone aparece mascarado, com um botão para mostrar (ver [Leads](./leads.md#telefone-mascarado)).

### Interações registradas

Interação é um registro manual, feito pela equipe, de algo que já aconteceu com o cliente.

| Tipo na tela | Valor | Uso |
|---|---|---|
| Reunião | `MEETING` | Padrão do formulário. |
| Ligação | `CALL` | |
| WhatsApp (fora do CRM) | `WHATSAPP` | Conversa feita fora do CRM, por exemplo no celular pessoal. As conversas do CRM entram sozinhas no histórico. |
| E-mail | `EMAIL` | |
| Nota | `NOTE` | |
| Atendimento | `SUPPORT` | Atendimento ou suporte de pós-venda. |

- Tipo e Resumo são obrigatórios. O resumo vai até 5.000 caracteres e não pode ficar em branco.
- "Quando" vem preenchido com agora. Na API, se não for informado, vale o momento do registro.
- "Quando" pode estar no passado, mas não mais de 5 minutos no futuro. Fora disso, o erro é "O histórico registra o que já aconteceu. Para algo futuro, crie uma tarefa." (`INTERACTION_IN_FUTURE`).
- O autor é sempre quem registrou. Não dá para registrar em nome de outra pessoa.
- Uma interação não pode ser editada. Para corrigir, exclua e registre de novo.
- Só o autor ou o administrador podem excluir uma interação, e o usuário ainda precisa conseguir ver o cliente. A exclusão é definitiva.
- Uma interação com data mais recente que o último contato atualiza o último contato do cliente.
- Excluir o lead exclui todas as interações dele.

### Linha do tempo (aba Histórico)

- Junta, numa só lista, as interações registradas e as mensagens do WhatsApp de todas as conversas vinculadas ao lead. A mais recente fica no topo.
- As mensagens do WhatsApp não são copiadas: são lidas direto da caixa de atendimento. Se a conversa deixar de estar vinculada ao lead, as mensagens dela saem do histórico.
- Mensagens recebidas aparecem como "WhatsApp · mensagem recebida". Mensagens enviadas aparecem como "WhatsApp · mensagem enviada", com o nome de quem enviou.
- A cor do ícone separa os tipos: verde para WhatsApp, azul para Reunião, Ligação e E-mail, e ouro para Nota e Atendimento. O tipo também aparece escrito.
- Mensagem sem texto (imagem, áudio, vídeo, documento) aparece como o tipo entre colchetes, por exemplo "[Imagem]".
- Mensagens do WhatsApp não podem ser excluídas pelo histórico.
- A tela carrega as 100 entradas mais recentes. A API devolve 50 por padrão e no máximo 200.

### Tarefas (aba Tarefas)

- Mostra todos os follow-ups do cliente: pendentes primeiro (prazo mais próximo no topo), depois os concluídos (conclusão mais recente primeiro).
- "Nova tarefa" já vem com o cliente como lead e o tipo Revisão periódica (`REVIEW`).
- Na aba dá para concluir, reabrir e editar. Excluir só pela tela Follow-ups.
- Regras de prazo, recorrência e atribuição em [Follow-ups](./follow-ups.md).

## Atualização em tempo real

- A tela Clientes recarrega sozinha quando alguém da empresa registra ou exclui uma interação, altera um follow-up, cadastra, altera ou exclui um lead, ou quando chega ou sai uma mensagem do WhatsApp.
- O recarregamento respeita a visibilidade de cada usuário.

## Quem pode fazer o quê

Vendedor e atendente seguem as mesmas regras. Perfis em [Equipe, perfis e acesso](./equipe-perfis-e-acesso.md).

| Ação | Administrador | Vendedor / Atendente |
|---|---|---|
| Ver clientes e cartões Clientes e Sem contato | Todos os clientes da empresa | Clientes em que é responsável e clientes sem responsável |
| Tarefas nos indicadores, na lista e em Próximos prazos | Todas | Só as atribuídas a si |
| Ver o histórico de um cliente | Qualquer cliente | Clientes que vê, incluindo registros feitos por outros membros |
| Registrar interação | Em qualquer cliente | Nos clientes que vê |
| Excluir interação | Qualquer uma | Só as que registrou |

- Para vendedor e atendente, cliente de outro responsável se comporta como inexistente ("não encontrado").

## Limitações atuais

- Não há cadastro próprio de cliente nem dados específicos de pós-venda (contrato, apólice, data de renovação). Tudo fica no lead e nas tarefas.
- Interações não podem ser editadas.
- Concluir uma tarefa de acompanhamento não atualiza o último contato. É preciso registrar uma interação.
- Os cartões do topo ignoram a busca e o filtro de interesse.
- Não há filtro por responsável nem por "Sem interesse" na lista de clientes.
- Na tela, os limites de inatividade são fixos (30, 60, 90 e 180 dias) e o prazo de "Vencem em" é sempre 30 dias.
- O histórico mostra no máximo as 100 entradas mais recentes; não há "carregar mais".
- O histórico só está na tela Clientes. A API aceita interações em qualquer lead visível, mas a tela de leads não as mostra.
- Mensagens trocadas fora do CRM só entram no histórico se alguém registrar uma interação do tipo WhatsApp (fora do CRM).

## A confirmar

- **Envio com falha conta como contato.** Uma mensagem enviada pelo CRM atualiza o último contato no momento do envio, mesmo que a entrega falhe depois. Ela também aparece no histórico como "mensagem enviada", sem indicar a falha.
- **Tarefa concluída como contato.** Confirmar se concluir um Check-in (`CHECK_IN`) ou uma Revisão periódica (`REVIEW`) deveria contar como último contato.

## Onde está no código

- Definição de cliente, lista, ordenações e indicadores de retenção: [CustomerService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/customer/CustomerService.java)
- Cálculo do último contato: função `app_lead_last_contact`, em [V17__ultimo_contato_do_lead.sql](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V17__ultimo_contato_do_lead.sql)
- Endpoints `GET /api/customers` e `GET /api/customers/summary`, limites de dias: [CustomerController.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/customer/CustomerController.java)
- Campos da lista e do resumo: [CustomerDtos.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/customer/CustomerDtos.java)
- Registro, exclusão e linha do tempo: [InteractionService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/interaction/InteractionService.java)
- Endpoints `GET /api/leads/{leadId}/timeline`, `POST /api/leads/{leadId}/interactions` e `DELETE /api/interactions/{id}`: [InteractionController.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/interaction/InteractionController.java)
- Validações e formato da linha do tempo: [InteractionDtos.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/interaction/InteractionDtos.java), [InteractionType.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/interaction/InteractionType.java)
- Tabela de interações e campos de pós-venda dos follow-ups: [V4__pos_venda.sql](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V4__pos_venda.sql)
- Tela: [customers-view.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/customers/components/customers-view.tsx), [retention-overview.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/customers/components/retention-overview.tsx), [customers-table.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/customers/components/customers-table.tsx), [customer-timeline.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/customers/components/customer-timeline.tsx), [customer-tasks.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/customers/components/customer-tasks.tsx), [use-customers-realtime.ts](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/customers/use-customers-realtime.ts)
- Testes: [CustomerIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/CustomerIT.java)
