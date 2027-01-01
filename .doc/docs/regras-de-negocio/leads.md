---
title: Leads
sidebar_position: 2
description: "Regras de cadastro, edição, responsável, visibilidade, qualificação, busca e exclusão de leads."
---

# Leads

Lead é a pessoa ou empresa que pode virar cliente. É o registro central do CRM: oportunidades, follow-ups, interações e conversas do WhatsApp ficam ligados a ele.

## Como um lead entra no CRM

- **Cadastro manual**, na tela Leads (botão "Novo lead"). Todos os perfis podem cadastrar.
- **WhatsApp**: quando um contato novo manda a primeira mensagem e não existe lead com o mesmo telefone, o sistema cria o lead automaticamente (detalhes em [Atendimento (WhatsApp)](./atendimento-whatsapp.md)). Esse lead nasce com:
  - nome do perfil do WhatsApp ou, se o contato não tiver nome, o número com "+";
  - telefone do contato;
  - origem WhatsApp (`WHATSAPP`), status Novo (`NEW`) e **sem responsável**.
- Não há importação de leads por planilha.

```mermaid
flowchart TD
    M["Cadastro manual na tela Leads"] --> Q{"O administrador escolheu um responsável?"}
    Q -- Sim --> R1["Responsável: a pessoa escolhida"]
    Q -- Não --> R2["Responsável: quem cadastrou"]
    W["Primeira mensagem de um contato novo no WhatsApp"] --> R3["Lead sem responsável, origem WhatsApp, status Novo"]
    R1 --> V1["Visível para o responsável e para o administrador"]
    R2 --> V1
    R3 --> V2["Visível para toda a equipe"]
```

## Campos

| Campo na tela | Obrigatório | Regras |
|---|---|---|
| Nome | Sim | Até 160 caracteres. Espaços nas pontas são removidos. A tela exige pelo menos 2 caracteres. |
| Telefone (WhatsApp) | Não | Guardado só com dígitos, no formato internacional sem "+" (ex.: `5511988887777`). A tela aceita de 10 a 15 dígitos e acrescenta o DDI 55 quando o número tem até 11 dígitos. |
| E-mail | Não | Precisa ter formato de e-mail. Até 254 caracteres. |
| Profissão ou ramo | Não | Texto livre, até 80 caracteres. Para pessoa jurídica, use o ramo da empresa. Ver [Profissão e cidade](#profissão-e-cidade). |
| Cidade e Estado | Não | Cidade em texto livre, até 80 caracteres, e a UF. Um pede o outro. Ver [Profissão e cidade](#profissão-e-cidade). |
| Origem | Sim | Uma das opções de [Origem](#origem). Na tela, o padrão é Site. |
| Status | Não | Sem valor, o lead nasce como Novo (`NEW`). Ver [Status](#status). |
| Interesse | Não | Um item ativo do catálogo. Ver [Interesse](#interesse). |
| Responsável | Não | Só aparece para o administrador. Ver [Responsável e visibilidade](#responsável-e-visibilidade). |
| Tipo de cliente | Não | Ver [Qualificação](#qualificação). |
| Prazo para decidir | Não | Ver [Qualificação](#qualificação). |
| Patrimônio ou valor estimado (R$) | Não | Ver [Qualificação](#qualificação). |
| Observações | Não | Até 5.000 caracteres. |

- Telefone e e-mail não são únicos: o sistema aceita dois leads com o mesmo telefone ou e-mail, sem aviso.
- Telefone ou observações preenchidos só com espaços são gravados como vazios.
- O telefone liga o lead às conversas do WhatsApp. Sem telefone, a ação "Abrir conversa" fica indisponível. Quando um contato novo escreve e há mais de um lead com o mesmo telefone, a conversa vai para o lead cadastrado primeiro.
- A data de cadastro ("Criado em") é registrada automaticamente.
- A edição substitui todos os campos: um campo opcional enviado vazio é apagado, inclusive o interesse. A única exceção é o responsável (vazio mantém o atual). Na tela isso não aparece, porque o formulário sempre envia todos os campos.

## Status

| Status (tela) | Valor | Como chega a esse status |
|---|---|---|
| Novo | `NEW` | Padrão de todo lead novo, manual ou do WhatsApp. |
| Em contato | `CONTACTED` | Escolhido no cadastro ou na edição. |
| Qualificado | `QUALIFIED` | Escolhido no cadastro ou na edição. |
| Desqualificado | `UNQUALIFIED` | Escolhido no cadastro ou na edição. |
| Cliente | `CUSTOMER` | Escolhido no cadastro ou na edição, ou automático quando uma oportunidade do lead fica numa etapa do tipo Ganho (`WON`). |

- Qualquer status pode ser trocado por qualquer outro na edição. Não há ordem obrigatória.
- A única mudança automática é para Cliente, ao ganhar uma oportunidade (ver [Ganhar e perder](./funil-e-oportunidades.md#ganhar-e-perder)). Ela vale mesmo que o lead esteja Desqualificado.
- O sistema nunca tira o status Cliente sozinho: reabrir, perder ou excluir a oportunidade ganha mantém o lead como Cliente.
- Criar ou mover oportunidades não muda o status do lead, exceto no caso de Ganho.
- Lead com status Cliente aparece na tela Clientes (ver [Clientes e pós-venda](./clientes-e-pos-venda.md)).

## Origem

| Origem (tela) | Valor |
|---|---|
| WhatsApp | `WHATSAPP` |
| Site | `WEBSITE` |
| Indicação | `REFERRAL` |
| Redes sociais | `SOCIAL_MEDIA` |
| Evento | `EVENT` |
| Outro | `OTHER` |

- A origem é obrigatória e pode ser trocada na edição.
- Leads criados pelo WhatsApp recebem a origem WhatsApp. Um lead cadastrado à mão também pode usar essa origem.
- A lista é fixa: a empresa não cria origens próprias.

## Responsável e visibilidade

**Responsável**

- No cadastro manual, o responsável é quem cadastrou, a menos que o administrador escolha outra pessoa.
- Só o administrador escolhe o responsável. Para vendedor e atendente o campo não aparece na tela.
- Se um vendedor ou atendente tentar, pela API, atribuir um lead a outra pessoa, o sistema recusa com a mensagem "Apenas o administrador pode atribuir leads a outros usuários".
- Só usuários ativos da empresa podem ser responsáveis.
- Na edição, deixar o responsável vazio mantém o atual. Não há como devolver um lead para "sem responsável".
- Só existem leads sem responsável quando eles chegam pelo WhatsApp. Eles funcionam como uma fila compartilhada da equipe, até alguém responder: **quem responde primeiro à conversa fica responsável pelo lead** (ver [Responsável pela conversa](./atendimento-whatsapp.md#responsável-pela-conversa)).
- O lead e a conversa do WhatsApp têm sempre o mesmo responsável: trocar em um muda o outro.
- Quem recebe um lead de outra pessoa é avisado pelo sino (ver [Notificações](./notificacoes.md)).
- Quem sai da equipe continua como responsável pelos leads que tinha (ver [Equipe, perfis e acesso](./equipe-perfis-e-acesso.md)). No formulário, aparece como "Nome (fora da equipe)". Dá para editar o lead sem trocar o responsável, mas quem saiu não pode ser escolhido para outro lead.

**Quem vê cada lead**

| Perfil | Leads que vê |
|---|---|
| Administrador (`ADMIN_EMPRESA`) | Todos os leads da empresa. |
| Vendedor (`VENDEDOR`) | Os leads de que é responsável e os sem responsável. |
| Atendente (`ATENDENTE`) | Os leads de que é responsável e os sem responsável. |

- Quem vê um lead pode editá-lo e excluí-lo. Isso inclui os sem responsável.
- Um lead que a pessoa não vê é tratado como inexistente: abrir, editar ou excluir responde "não encontrado".
- A mesma regra vale para ligar um lead a uma oportunidade, a um follow-up, a uma interação ou a uma conversa: só entram os leads que a pessoa vê.
- Nenhuma empresa vê leads de outra.

## Qualificação

Três campos opcionais e fixos, no bloco "Qualificação (opcional)" do formulário.

| Campo | Valores |
|---|---|
| Tipo de cliente | Pessoa física (`PF`), Pessoa jurídica (`PJ`) ou Não informado. |
| Prazo para decidir | Imediato (`IMMEDIATE`), Até 3 meses (`UP_TO_3_MONTHS`), Até 12 meses (`UP_TO_12_MONTHS`), Sem pressa (`NO_RUSH`) ou Não informado. |
| Patrimônio ou valor estimado (R$) | Quanto o lead tem ou pretende investir/contratar. Maior ou igual a zero, com até 12 dígitos inteiros e 2 casas decimais. |

- O valor estimado do lead é independente do valor das oportunidades. Um não é calculado a partir do outro.
- Não há campos personalizados.

## Profissão e cidade

Ajudam a equipe a reconhecer a pessoa antes de falar com ela.

- Os três campos são opcionais. Cidade e estado andam juntos: não dá para salvar só um dos dois. Deixar os dois vazios apaga a informação.
- Aparecem sob o nome na lista de leads ("Arquiteta · Recife, PE") e na ficha do cliente. A cidade aparece também no topo da conversa (ver [Atendimento (WhatsApp)](./atendimento-whatsapp.md#caixa-de-atendimento-compartilhada)).
- Na ficha do cliente, o rótulo é "Ramo" para pessoa jurídica e "Profissão" para os demais.
- Um lead que chega pelo WhatsApp nasce sem esses dados. Na lista, quem não tem profissão nem cidade mostra o telefone mascarado sob o nome ou, se não tiver telefone, o e-mail.
- A cidade é texto livre, sem conferência com a UF.

## Interesse

- Cada lead tem no máximo um interesse (o interesse principal), escolhido no catálogo da empresa. É opcional ("Não informado").
- No formulário, só aparecem itens ativos do catálogo.
- Se o item for desativado depois, o lead continua com ele, marcado como "(desativado)".
- Se o lead trocar para outro interesse, não pode voltar para o item desativado. O sistema recusa com a mensagem "Este interesse está desativado no catálogo".
- O interesse do lead aparece no card das oportunidades dele e serve de filtro em Leads, Funil, Clientes e Dashboard.
- Regras do catálogo em [Catálogo de serviços](./catalogo-de-servicos.md).

## Último contato

A coluna "Último contato" da lista mostra quando a empresa e o lead se falaram pela última vez.

- O cálculo é o mesmo da tela Clientes: a data mais recente entre a última interação registrada, a última mensagem do WhatsApp (recebida ou enviada) e o fechamento da primeira oportunidade ganha. O detalhe está em [Último contato e dias sem contato](./clientes-e-pos-venda.md#último-contato-e-dias-sem-contato).
- Se nada disso existir, a coluna mostra "Nenhum contato". Cadastrar ou editar o lead, criar uma oportunidade e concluir um follow-up não contam como contato.
- Nas últimas 24 horas, o texto é "há 5 minutos" ou "há 8 horas". Depois disso, "ontem" ou "há 12 dias". Passar o mouse mostra a data e a hora.

## Telefone mascarado

- Nas telas, o telefone aparece com o meio escondido, para quem olha de fora não ver o número: "(19) 9••••-4821". Vale para todos os perfis.
- O botão de olho mostra o número completo, só naquele lugar. O número volta a ficar escondido ao clicar de novo, trocar de contato ou sair da tela.

| Onde | O que aparece |
|---|---|
| Ficha do cliente e topo da conversa | Mascarado, com o botão de olho |
| Lista de leads, só em quem não tem profissão nem cidade | Só mascarado |
| Lista de conversas, busca global e escolha do lead nos formulários | Só mascarado |
| Formulário do lead | Completo, porque é onde se edita |

- Número de fora do Brasil mostra só os 4 últimos dígitos: "+•••• 5678".
- A busca por telefone funciona com o número completo ou parte dele.
- É uma proteção de tela, não de acesso: a API envia o número completo a quem pode ver o lead ou a conversa, e mostrar o número não fica registrado.

## Busca, filtros e ordenação

- O topo da tela mostra quantos leads a pessoa vê e quantos deles foram cadastrados nos últimos 30 dias de calendário, contando hoje, como no [Dashboard](./dashboard.md#período) ("248 leads · 37 novos nos últimos 30 dias"). Para vendedor e atendente, diz também "seus ou sem responsável". Esses números não seguem a busca nem os filtros; a contagem do resultado fica abaixo da lista.
- A busca procura por nome, e-mail, telefone ou nome do interesse, em qualquer parte do texto.
- A busca não diferencia maiúsculas, mas diferencia acentos: "joao" não encontra "João" pelo nome.
- No telefone, a busca usa só os dígitos digitados: "98888-7777" encontra o lead com telefone `5511988887777`. Se o termo tiver letras, o telefone não é comparado.
- O interesse só entra na busca desta tela. A [busca global](./busca-global.md) e a escolha do lead nos formulários procuram só por nome, e-mail e telefone, para quem digita "Pat" achar a Patrícia antes de todos os leads de "Planejamento patrimonial". Na API, `searchInterest=true` liga essa parte.
- Filtros disponíveis: Status, Origem, Interesse e Responsável. O filtro por Responsável aparece só para o administrador.
- O filtro por Responsável também lista quem saiu da equipe, como "Nome (fora da equipe)", para o administrador achar os leads que ficaram com a pessoa e repassá-los.
- O filtro por Interesse lista todos os itens do catálogo, inclusive os desativados (marcados como "(desativado)").
- Busca e filtros se somam: o lead precisa atender a todos.
- Vendedor e atendente buscam e filtram só dentro dos leads que veem.
- A lista mostra 20 leads por página, dos cadastrados mais recentemente para os mais antigos.
- Cada linha mostra o nome com a profissão e a cidade, a origem, o interesse, o responsável, o status, o último contato e a data de cadastro. Telefone e e-mail não são colunas: ficam no formulário do lead, e a busca encontra os dois.
- Dá para ordenar por Nome, Origem, Status, Último contato e Criado em. Na ordem por Último contato, quem nunca teve contato entra pela data de cadastro, como na tela Clientes.

## Lista ao vivo

- A tela Leads muda sozinha, sem recarregar a página, quando alguém da empresa cadastra, edita ou exclui um lead, quando um número novo vira lead pelo WhatsApp e quando uma oportunidade ganha torna o lead Cliente. Mensagens do WhatsApp e interações registradas atualizam o último contato. A lista e os números do topo acompanham juntos.
- Cada pessoa continua vendo só os leads que pode ver. Se o administrador passa um lead para outra pessoa, ele some da lista de quem o tinha.
- Busca, filtros, ordem e página são mantidos. Se a última página ficar vazia, a tela volta para a anterior.
- Com o formulário aberto, se outra pessoa salvar o mesmo lead, os campos que ainda não foram mexidos mostram os valores novos, e os que já foram ficam como a pessoa digitou. Ao salvar, vale o que está no formulário.
- Quando um número novo vira lead, vendedores e atendentes com o CRM aberto veem por alguns segundos, em qualquer tela, o aviso "Novo lead cadastrado", com o nome e "via WhatsApp". O botão "Ver" abre a conversa. O administrador recebe esse aviso pelo sino (ver [Notificações](./notificacoes.md#aviso-rápido)).

## Exclusão

- Quem vê o lead pode excluí-lo, em qualquer perfil. A tela pede confirmação.
- A exclusão é definitiva: não há lixeira nem como desfazer.
- Junto com o lead, são excluídos:
  - as oportunidades do lead;
  - os follow-ups ligados ao lead ou a essas oportunidades;
  - as interações registradas no histórico do lead.
- A conversa do WhatsApp com o contato não é excluída. Ela fica no Atendimento sem lead vinculado, e novas mensagens desse contato não criam um lead novo (ver [Atendimento (WhatsApp)](./atendimento-whatsapp.md)).

## Quem pode fazer o quê

| Ação | Administrador | Vendedor | Atendente |
|---|---|---|---|
| Cadastrar lead | Sim | Sim | Sim |
| Ver, editar e excluir | Todos os leads | Os próprios e os sem responsável | Os próprios e os sem responsável |
| Escolher o responsável | Qualquer usuário ativo | Não; assume o lead ao responder primeiro à conversa | Não; assume o lead ao responder primeiro à conversa |
| Filtrar por responsável | Sim | Não | Não |

Com a assinatura da empresa inativa, a tela de leads fica bloqueada para todos os perfis (ver [Assinatura e cobrança](./assinatura-e-cobranca.md)). Os perfis estão descritos em [Equipe, perfis e acesso](./equipe-perfis-e-acesso.md).

## Limitações atuais

- Não dá para tirar o responsável de um lead (voltar para "sem responsável").
- Na tela Leads, vendedor e atendente não conseguem assumir um lead sem responsável. Eles assumem respondendo à conversa dele no Atendimento.
- Não há aviso nem bloqueio de lead duplicado (mesmo telefone ou e-mail).
- Não há filtro por "sem responsável", por tipo de cliente, por prazo ou por valor estimado.
- A busca não ignora acentos.
- A busca e os filtros não olham a profissão nem a cidade.
- A tela de leads mostra só a data do último contato. O histórico com as mensagens e interações está na ficha do cliente, na tela Clientes.
- Ordenar por Status ou Origem segue a ordem alfabética do valor interno (ex.: `CONTACTED` antes de `NEW`), não a dos rótulos da tela.
- Origens e status são listas fixas, e não há campos personalizados.
- Não há importação nem exportação de leads.
- A exclusão não tem lixeira.
- Um contato do WhatsApp sem nome de perfil vira um lead com o telefone no lugar do nome. Esse número aparece completo, porque o nome não é mascarado.
- Desativar um usuário não transfere os leads dele, e não há transferência em lote.

## A confirmar

- **Remover o responsável**: decidir se o administrador deve poder devolver um lead para "sem responsável" (item 5 de [Pendências](../pendencias.md)).
- **Assumir lead sem responsável**: a API já deixa vendedor e atendente indicarem a si mesmos como responsáveis, mas a tela só oferece esse caminho respondendo à conversa. Decidir se deve haver também uma ação "Assumir", sem precisar responder.
- **Exclusão de lead da fila compartilhada**: hoje qualquer vendedor ou atendente pode excluir um lead sem responsável, que é visível para toda a equipe. Decidir se a exclusão deve ficar restrita ao administrador ou ao responsável.
- **Status Cliente permanente**: decidir se o lead deve deixar de ser Cliente quando a única oportunidade ganha é reaberta, perdida ou excluída.
- **Leads sem responsável no dashboard do vendedor**: o indicador "Leads" do vendedor soma os dele e os sem responsável (item 6 de [Pendências](../pendencias.md); ver [Dashboard](./dashboard.md)).

## Onde está no código

- [LeadService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/lead/LeadService.java): cadastro, edição, responsável, visibilidade e exclusão.
- [LeadSpecifications.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/lead/LeadSpecifications.java): busca, filtros e regra de visibilidade da listagem.
- [LeadDtos.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/lead/LeadDtos.java): validações dos campos.
- [Lead.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/lead/Lead.java), [LeadStatus.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/lead/LeadStatus.java), [LeadSource.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/lead/LeadSource.java), [ClientType.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/lead/ClientType.java), [LeadTimeframe.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/lead/LeadTimeframe.java): entidade e valores.
- [Location.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/common/Location.java) e [V16__profissao_e_cidade_do_lead.sql](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V16__profissao_e_cidade_do_lead.sql): profissão, cidade e a regra "cidade e estado juntos", a mesma do cadastro da empresa.
- [V17__ultimo_contato_do_lead.sql](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V17__ultimo_contato_do_lead.sql): cálculo do último contato, usado em Leads e em Clientes.
- [PhoneNumbers.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/common/PhoneNumbers.java): normalização do telefone.
- [WhatsAppWebhookService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/messaging/whatsapp/WhatsAppWebhookService.java): criação automática de leads pelo WhatsApp (`createLead`).
- [use-leads-realtime.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/leads/use-leads-realtime.tsx): lista ao vivo e aviso de lead novo. Os eventos `lead.updated` e `lead.received` estão em [RealtimeEvent.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/realtime/RealtimeEvent.java).
- [V1__schema_inicial.sql](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V1__schema_inicial.sql), [V3__campos_opcionais_do_lead.sql](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V3__campos_opcionais_do_lead.sql), [V4__pos_venda.sql](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V4__pos_venda.sql): tabela `leads` e o que é excluído em cascata.
- [schemas.ts](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/leads/schemas.ts), [lead-form-sheet.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/leads/components/lead-form-sheet.tsx), [leads-view.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/leads/components/leads-view.tsx): validações e comportamento da tela. As colunas estão em [leads-table.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/leads/components/leads-table.tsx).
- [labels.ts](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/lib/labels.ts): rótulos em pt-BR.
- Testes: [CrmIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/CrmIT.java), [AccessControlIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/AccessControlIT.java), [CatalogIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/CatalogIT.java), [CustomerIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/CustomerIT.java) (último contato), [RealtimeIT.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/RealtimeIT.java) (lista ao vivo).
