---
title: Atendimento (WhatsApp)
sidebar_position: 8
description: Regras da caixa de atendimento do WhatsApp, do vínculo das conversas com leads e da configuração do número da empresa.
---

# Atendimento (WhatsApp)

A tela Atendimento é a caixa de entrada do WhatsApp Business da empresa. Ela reúne as conversas com os contatos, permite responder pelo CRM e cria leads automaticamente quando um número novo escreve.

## Caixa de atendimento compartilhada

- A caixa é da empresa, não de cada usuário. Todas as conversas aparecem para todos os perfis (Administrador, Vendedor e Atendente), seja quem for o responsável por elas.
- Cada contato tem uma única conversa na empresa, com todo o histórico. Um mesmo número nunca abre duas conversas.
- A lista é dividida em abas: Abertas, Minhas e Resolvidas (ver [Abas, encerrar e reabrir](#abas-encerrar-e-reabrir)).
- A lista mostra primeiro a conversa com a mensagem mais recente. Ela traz 50 por vez, e o botão "Carregar mais conversas" traz as seguintes.
- Cada item da lista mostra o nome do contato, a prévia e o horário da última mensagem e quantas mensagens não foram lidas. O horário é a hora, se foi hoje ("09:41"), "Ontem", o dia da semana até seis dias atrás ("Seg") ou a data. Passar o mouse mostra a data e a hora completas.
- O item Atendimento do menu mostra, em qualquer tela, quantas **conversas** têm mensagem não lida (não o total de mensagens). O número é o mesmo para toda a equipe e muda em tempo real quando chega mensagem ou alguém abre a conversa.
- O nome do contato vem do perfil do WhatsApp ou, nas conversas iniciadas pelo CRM, do nome do lead. Sem nome, a lista mostra o telefone.
- O telefone aparece mascarado na lista e no topo da conversa, onde um botão mostra o número completo (ver [Leads](./leads.md#telefone-mascarado)).
- Entre o nome e o telefone, o topo da conversa diz quem é a pessoa: "Lead" ou "Cliente", o interesse e a cidade ("Lead · Consórcio · Recife, PE"). Só aparece o que estiver preenchido no lead. No painel estreito, como no celular, a linha some para dar espaço às mensagens.
- Essa linha segue a regra de quem vê o lead: o administrador vê em todas as conversas; vendedor e atendente, nas próprias e nas sem responsável (ver [Leads](./leads.md#responsável-e-visibilidade)).
- A busca procura no nome do contato e no telefone, que pode ser digitado com ou sem formatação: "(21) 97777" e "2197777" encontram o mesmo contato. Ela olha só a aba aberta; a [busca global](./busca-global.md), no topo do app, olha todas as conversas.
- Ao abrir uma conversa, aparecem as 50 mensagens mais recentes. O botão "Carregar mensagens anteriores" traz as anteriores.
- As mensagens são separadas por dia: "Hoje", "Ontem" ou a data.
- Quando a conversa tem lead, o botão "Ver lead", no topo, abre os detalhes dele. Em tela estreita, ele fica no menu "..." ao lado do responsável, junto com Encerrar e Reabrir.
- Mensagens novas e mudanças de status aparecem em tempo real para toda a equipe. O selo no topo da tela mostra a conexão: Tempo real, Conectando... ou Desconectado.
- Cada mensagem enviada registra quem a enviou. O nome dessa pessoa aparece acima do balão, uma vez só quando ela manda várias seguidas no mesmo dia.
- As mensagens de uma conversa vinculada a um lead também aparecem no histórico desse lead (ver [Clientes e pós-venda](./clientes-e-pos-venda.md)).

## Responsável pela conversa

O responsável diz quem cuida do contato e recebe os avisos da conversa. Ele não limita a equipe: todos continuam vendo e respondendo todas as conversas.

- **Quem responde primeiro assume.** A conversa de um número novo nasce sem responsável. A primeira pessoa que responder fica responsável pela conversa **e pelo lead**. Vale para todos os perfis, com texto ou com template.
- Enquanto não há responsável, a tela avisa acima do campo de mensagem: "Quem responder primeiro fica responsável pela conversa e pelo lead."
- Abrir a conversa não é assumir. Uma mensagem que o WhatsApp recusa na hora do envio também não conta.
- Se duas pessoas responderem ao mesmo tempo, só uma assume. As duas mensagens são enviadas.
- Depois que alguém assume, outras pessoas podem responder sem mudar o responsável.
- Quando alguém assume, o lead deixa de aparecer para os outros vendedores e atendentes (ver [Leads](./leads.md#responsável-e-visibilidade)). A conversa continua na caixa de todos.
- **Conversa e lead têm sempre o mesmo responsável.** Trocar em um muda o outro, seja no topo da conversa ou no formulário do lead. Oportunidades e follow-ups não mudam junto.
- A conversa de um lead que já tem responsável nasce com ele, tanto quando o contato escreve quanto quando a equipe inicia a conversa.
- Só o administrador troca o responsável, no seletor do topo da conversa. Ele escolhe entre os membros ativos. Os outros perfis só veem o nome.
- Quem recebe a conversa é avisado pelo sino: "Uma conversa foi atribuída a você" (ver [Notificações](./notificacoes.md)). Quem deixa de ser responsável não é avisado.
- Não dá para tirar o responsável e voltar para "Sem responsável".
- Quem sai da equipe continua como responsável e aparece para o administrador como "Nome (fora da equipe)". Responder a essa conversa não muda o responsável; o administrador precisa passá-la a outra pessoa.
- Se o lead for excluído, a conversa mantém o responsável que tinha. A partir daí, a troca vale só para ela.
- Em tela estreita, o topo mostra só o avatar do responsável.

## Quem está na conversa e quem está digitando

Como todos podem responder todas as conversas, a tela mostra quando um colega já está com a mesma conversa aberta, para duas pessoas não responderem ao mesmo tempo sem saber.

- **Na conversa.** O topo da conversa mostra o avatar, com um ponto verde, de cada colega que está com ela aberta. Passar o mouse mostra o nome. Você não aparece para si mesmo.
- Vale para todos os perfis. É só um aviso: estar na conversa não faz da pessoa a responsável nem impede os outros de responder.
- O painel largo mostra até três colegas e o texto "Na conversa". Quando não cabem todos, o último lugar mostra quantos faltam ("+2"). Em tela estreita, aparecem menos avatares.
- O colega some na hora quando abre outra conversa, sai do Atendimento ou fecha a aba.
- Com a aba do navegador escondida ou minimizada, ou se a internet cair, ele some em até um minuto. Ao voltar para a aba, aparece de novo.
- Quem está com a mesma conversa em duas abas ou aparelhos aparece uma vez só, e continua aparecendo enquanto uma delas estiver aberta.
- **Digitando.** Quando um colega escreve, "Arthur Ribeiro está digitando" aparece no fim do histórico, do lado das mensagens da empresa. Some quando ele envia, apaga o texto ou fica 4 segundos sem digitar.
- Se a pessoa estiver lendo mensagens antigas, o aviso de digitação não move o histórico.
- O cliente não vê nada disso, e nada fica guardado: não há registro de quem abriu a conversa nem de quando.

## Abas, encerrar e reabrir

| Aba | O que mostra |
|---|---|
| Abertas | Todas as conversas em andamento, da equipe toda. É a aba em que a tela abre |
| Minhas | As abertas em que você é o responsável |
| Resolvidas | Todas as encerradas, da equipe toda |

- Abertas e Minhas mostram quantas conversas têm. O número e a lista mudam em tempo real. Resolvidas não mostra número, porque só cresce.
- Encerrar tira a conversa de Abertas e a leva para Resolvidas. Nada é apagado: o histórico, o lead e o responsável continuam os mesmos, e o cliente não é avisado.
- Todos os perfis podem encerrar e reabrir qualquer conversa, não só as próprias.
- **Conversa com mensagem não lida não pode ser encerrada**: "Há mensagem não lida nesta conversa. Leia antes de encerrar." Sem isso, uma mensagem que chegasse na hora de encerrar sumiria da lista de abertas sem ninguém ver.
- A conversa encerrada volta para Abertas, com o mesmo responsável, quando:
  - o contato escreve;
  - alguém da equipe envia uma mensagem (a tela avisa: "Conversa encerrada. Ao enviar mensagem, ela reabre."), mesmo que o WhatsApp a recuse;
  - alguém clica em "Reabrir".
- A volta de um contato não gera aviso no sino. Ela aparece no contador do menu, como toda mensagem não lida (ver [Notificações](./notificacoes.md)).
- Depois de encerrada, a conversa continua aberta na tela de quem a está vendo, com o botão "Reabrir".
- Um link para a conversa, como o da busca global, o do sino ou o "Abrir conversa" do lead, abre a conversa mesmo que ela esteja encerrada. Abrir não reabre.

## Mensagem de um número novo

```mermaid
flowchart TD
    A["Cliente envia mensagem para o número da empresa"] --> B{"Número configurado em uma empresa e canal ativo?"}
    B -->|não| X["Mensagem descartada"]
    B -->|sim| C{"Já existe conversa com esse contato?"}
    C -->|sim| G["Mensagem entra na conversa, que reabre se estava encerrada"]
    C -->|não| D{"Existe lead da empresa com o mesmo telefone?"}
    D -->|sim| E["Nova conversa vinculada ao lead mais antigo com esse telefone, com o responsável dele"]
    D -->|não| F["Novo lead: origem WhatsApp, status Novo, sem responsável"]
    F --> E2["Nova conversa vinculada ao novo lead, sem responsável até alguém responder"]
    E --> G
    E2 --> G
    G --> H["Não lidas + 1, janela de 24 h reaberta, equipe vê em tempo real"]
```

- O CRM identifica a empresa pelo número que recebeu a mensagem.
- Se esse número não estiver configurado em nenhuma empresa, ou se o canal estiver desativado, a mensagem é descartada. Ela não fica guardada para depois.
- Se já existe conversa com o contato, a mensagem entra nessa conversa. Se ela estava encerrada, reabre.
- Se não existe, o CRM cria a conversa e a vincula a um lead:
  - primeiro procura um lead da empresa com exatamente o mesmo telefone. Se houver mais de um, usa o mais antigo;
  - se não encontrar, cria um lead com o nome do perfil do WhatsApp (ou com o telefone precedido de "+", quando não há nome), origem WhatsApp (`WHATSAPP`), status Novo (`NEW`) e sem responsável.
- Lead sem responsável fica visível para toda a equipe. É a fila de leads que chegam pelo WhatsApp (ver [Leads](./leads.md)).
- Quando um lead é criado assim, a equipe inteira com o CRM aberto vê o aviso "Novo lead cadastrado", com o nome e "via WhatsApp". Para os administradores, ele também fica no sino (ver [Notificações](./notificacoes.md#aviso-rápido)).
- O vínculo entre conversa e lead é definido só quando a conversa é criada. Se o telefone do lead mudar depois, a conversa continua vinculada ao mesmo lead.
- Se a primeira mensagem chegar sem nome de perfil, o nome do contato é preenchido quando uma mensagem trouxer o nome. Depois disso, o nome não muda mais.
- Se o WhatsApp entregar a mesma mensagem mais de uma vez, ela é registrada uma única vez (detalhe técnico na [arquitetura](../tecnico/arquitetura.md), seção 5).

### Atenção ao nono dígito

- O vínculo com o lead compara o telefone exatamente, dígito a dígito, com DDI e DDD.
- O WhatsApp pode informar celulares brasileiros sem o nono dígito: por exemplo, `552177776666` em vez de `5521977776666`.
- Quando isso acontece:
  - um lead cadastrado com o nono dígito não é encontrado, e o CRM cria um segundo lead, sem responsável;
  - uma conversa iniciada pelo CRM (com o nono dígito) e a resposta do cliente (sem ele) ficam em duas conversas diferentes.
- O tratamento das duas variantes ainda não foi feito. É um próximo passo registrado na [arquitetura](../tecnico/arquitetura.md), seção 5.
- O vínculo também depende de o telefone do lead ter DDI. A regra de cadastro do telefone está em [Leads](./leads.md).

## Iniciar conversa a partir de um lead

- A ação "Abrir conversa" fica no menu de cada lead na lista de leads e na ficha do cliente no pós-venda. Na lista de leads, ela fica desabilitada quando o lead não tem telefone.
- Só é possível iniciar conversa com um lead que o usuário enxerga (ver a tabela em Quem pode fazer o quê, abaixo).
- O lead precisa ter telefone: "O lead não possui telefone cadastrado".
- A empresa precisa ter um número ativo: "Nenhum número de WhatsApp configurado para a empresa".
- Se já existe conversa com esse telefone, o CRM abre a conversa existente, mesmo que ela esteja vinculada a outro lead. Não cria uma segunda conversa.
- Se não existe, o CRM cria a conversa vinculada ao lead, com o nome do lead como nome do contato.
- A conversa iniciada pelo CRM começa fora da janela de 24 h. A primeira mensagem precisa ser um template aprovado.

## Janela de 24 h e templates

- A janela de atendimento fica aberta por 24 h a partir da última mensagem recebida do cliente, pelo horário informado pelo WhatsApp.
- Só mensagens do cliente reabrem a janela. Mensagens enviadas pela empresa não reabrem.
- Dentro da janela, a tela oferece o campo de texto livre, com até 4.096 caracteres. Enter envia e Shift+Enter quebra a linha.
- Enquanto uma mensagem está sendo enviada, apertar Enter de novo não a repete. Se o CRM não conseguir enviar, o texto continua no campo. Se quem recusar for o WhatsApp, a mensagem entra no histórico como Falhou.
- Fora da janela, só é possível enviar template aprovado. Texto livre é recusado com "Fora da janela de 24h do WhatsApp: envie um template aprovado para retomar a conversa".
- A tela troca o campo de envio sozinha. Fora da janela, ela mostra o formulário de template com o aviso "Fora da janela de 24h desde a última mensagem do cliente, o WhatsApp só aceita templates aprovados pela Meta."
- O CRM confere a janela no momento do envio. Se a janela fechar com a conversa aberta na tela, o texto é recusado, mesmo que o campo de texto ainda apareça.
- Para enviar um template, o usuário digita o nome do template aprovado na Meta (letras minúsculas, números e _) e o idioma (padrão `pt_BR`).
- O template é enviado sem variáveis.
- O CRM não confere se o template existe ou está aprovado. Se a Meta recusar, a mensagem fica como Falhou.
- No histórico, o template aparece como "[template] nome_do_template".
- Não é possível enviar mensagem vazia: o texto ou o nome do template é obrigatório.

## Status das mensagens

| Na tela | Valor | Significado |
|---|---|---|
| Enviando | `PENDING` | Mensagem registrada, aguardando a resposta do WhatsApp |
| Enviada | `SENT` | O WhatsApp aceitou a mensagem |
| Entregue | `DELIVERED` | A mensagem chegou ao aparelho do cliente |
| Lida | `READ` | O cliente leu a mensagem |
| Falhou | `FAILED` | O WhatsApp recusou a mensagem ou a comunicação falhou |
| Recebida | `RECEIVED` | Mensagem enviada pelo cliente |

- Toda mensagem enviada começa como Enviando. Ela vira Enviada quando o WhatsApp a aceita, ou Falhou quando o WhatsApp recusa ou não responde.
- Entregue e Lida chegam depois, por avisos do WhatsApp.
- O status só avança: Enviando, Enviada, Entregue, Lida. Um aviso fora de ordem, como Entregue depois de Lida, é ignorado.
- Falhou pode chegar depois de Enviada, Entregue ou Lida e passa a valer.
- Falhou e Recebida são finais: depois deles, o status não muda mais.
- O motivo da falha fica guardado e aparece ao passar o mouse sobre o ícone de status. No momento do envio, a tela também mostra o erro (ou "O WhatsApp recusou a mensagem.", quando não há detalhe).
- Quando a falha chega depois do envio, o responsável pela conversa é avisado pelo sino (ver [Notificações](./notificacoes.md)).
- A mensagem que falhou continua no histórico, destacada, e conta como a última mensagem da conversa. Ela não é reenviada automaticamente.

## Não lidas

- Cada mensagem recebida soma 1 ao contador de não lidas da conversa.
- O contador é da conversa e vale para a equipe toda. Quando qualquer pessoa abre a conversa, o contador zera para todos.
- Com a conversa aberta na tela, as mensagens que chegam são marcadas como lidas na hora.
- Mensagens enviadas pela empresa não mudam o contador.
- O sino avisa só da primeira mensagem de um contato, não de cada mensagem (ver [Notificações](./notificacoes.md)).
- Marcar como lida no CRM não avisa o cliente: nenhuma confirmação de leitura é enviada ao WhatsApp.

## Tipos de mensagem

| Tipo recebido no WhatsApp | Como fica no CRM | O que é guardado |
|---|---|---|
| Texto | Texto (`TEXT`) | O texto completo |
| Imagem ou figurinha | Imagem (`IMAGE`) | Só o aviso de tipo não suportado |
| Áudio | Áudio (`AUDIO`) | Só o aviso de tipo não suportado |
| Vídeo | Vídeo (`VIDEO`) | Só o aviso de tipo não suportado |
| Documento | Documento (`DOCUMENT`) | Só o aviso de tipo não suportado |
| Qualquer outro tipo (por exemplo, localização ou reação) | Mensagem (`OTHER`) | Só o aviso de tipo não suportado |

- Uma mensagem de tipo não suportado fica registrada com o texto "[tipo não suportado(a) no MVP]", com o nome do tipo em inglês. Exemplo: "[image não suportado(a) no MVP]".
- O arquivo de mídia não é baixado nem exibido.
- Mesmo sem conteúdo, a mensagem de tipo não suportado conta como não lida e reabre a janela de 24 h.
- O CRM envia apenas texto e template. Não envia imagem, áudio, vídeo nem documento.

## Configuração do número da empresa

- Só o Administrador vê e altera a configuração, em Configurações › WhatsApp.
- Cada empresa tem um único número. Salvar de novo altera esse mesmo número. Não é possível cadastrar um segundo número.
- Campos:
  - Phone Number ID: obrigatório, só números;
  - Número exibido: opcional;
  - WhatsApp Business Account ID (WABA): opcional, só números;
  - Access token: obrigatório na primeira configuração;
  - Canal ativo: ligado por padrão.
- O Phone Number ID é único na plataforma. Um número já vinculado a outra empresa é recusado com "Este número já está vinculado a outra empresa".
- Excluir a empresa apaga a configuração do WhatsApp e libera o número na hora. As mensagens que chegam nele deixam de entrar no CRM. Se a empresa for restaurada, o canal precisa ser configurado de novo (ver [Equipe, perfis e acesso](./equipe-perfis-e-acesso.md), seção Excluir a empresa).
- Sem token na primeira configuração, o CRM recusa com "Informe o access token do WhatsApp". Na edição, deixar o token em branco mantém o atual.
- O token nunca é devolvido nem exibido. A tela só indica que existe um token salvo ("•••••••• (mantido)"). Ele é guardado cifrado (ver [arquitetura](../tecnico/arquitetura.md), seção 5).
- O CRM não testa o token ao salvar. Um token inválido só aparece no primeiro envio, que fica como Falhou.
- Trocar o Phone Number ID troca o número de todas as conversas, inclusive as antigas: as respostas passam a sair pelo número novo, e o que chega no número antigo deixa de entrar no CRM.
- Com o Canal ativo desligado:
  - não é possível enviar mensagens nem iniciar conversas ("Nenhum número de WhatsApp configurado para a empresa");
  - as mensagens recebidas são descartadas.
- O app da Meta precisa enviar os avisos de mensagens para o CRM. O passo a passo técnico está na [arquitetura](../tecnico/arquitetura.md), seção Próximos passos.

## Quem pode fazer o quê

| Ação | Administrador | Vendedor | Atendente |
|---|---|---|---|
| Ver todas as conversas da empresa | Sim | Sim | Sim |
| Responder com texto ou template | Sim | Sim | Sim |
| Abrir conversa (zera as não lidas) | Sim | Sim | Sim |
| Ver quem está na conversa e quem está digitando | Sim | Sim | Sim |
| Assumir a conversa e o lead, respondendo primeiro | Sim | Sim | Sim |
| Trocar o responsável pela conversa | Sim | Não | Não |
| Encerrar e reabrir qualquer conversa | Sim | Sim | Sim |
| Iniciar conversa a partir de um lead | Qualquer lead | Leads próprios e sem responsável | Leads próprios e sem responsável |
| Abrir o lead vinculado à conversa | Sempre | Só se o lead for próprio ou sem responsável | Só se o lead for próprio ou sem responsável |
| Ver e alterar a configuração do número | Sim | Não | Não |

Os perfis e a matriz completa por módulo estão em [Equipe, perfis e acesso](./equipe-perfis-e-acesso.md#perfis).

## Limitações atuais

- Mídia: o CRM não baixa nem exibe imagem, áudio, vídeo ou documento recebidos, e não envia mídia.
- Templates: o nome é digitado à mão. Não há lista dos templates aprovados nem envio com variáveis.
- Nono dígito: celulares brasileiros podem gerar lead e conversa duplicados (ver acima).
- Não há filtro de conversas por não lidas nem pelas de outro responsável. A aba Minhas mostra só as de quem está usando.
- Conversa e lead não podem ter responsáveis diferentes (por exemplo, um atendente na conversa e um vendedor no lead).
- Não fica registrado quem encerrou ou reabriu a conversa, nem quando.
- A conversa não é encerrada sozinha por falta de resposta.
- A tela não mostra quando o **contato** está digitando: a API oficial do WhatsApp não informa isso.
- Só dá para saber quem está na conversa aberta. Não há uma lista de quem está online no CRM.
- O contador de não lidas é único para a equipe. Não existe "não lida" por usuário nem "marcar como não lida".
- Uma mensagem que falhou não pode ser reenviada. É preciso escrever de novo.
- Só um número de WhatsApp por empresa.
- Com o canal desativado, as mensagens recebidas se perdem.
- Mensagens trocadas antes de o número ser configurado no CRM não são importadas.
- Configurar o número exige copiar o Phone Number ID e o token do app da Meta. Ainda não há conexão guiada (Embedded Signup).

## A confirmar

- **Recebimento com a assinatura bloqueada.** Mensagens continuam sendo recebidas e leads continuam sendo criados quando a assinatura está em Aguardando ativação ou Cancelada. Nesse estado, a equipe não acessa a caixa e o administrador não consegue desligar o canal (ver [Assinatura e cobrança](./assinatura-e-cobranca.md)).
- **Conversas de leads de colegas.** Vendedor e Atendente veem e respondem conversas de leads de outros vendedores, mas não conseguem abrir esses leads. Confirmar se é o comportamento desejado.
- **Canal desativado.** A tela descreve o Canal ativo como "pausar envio e recebimento", mas as mensagens recebidas nesse período são descartadas, não pausadas. Decidir se devem ser guardadas.
- **Lead excluído.** Quando o lead vinculado é excluído, a conversa fica sem lead. As novas mensagens desse número não criam outro lead, e "Abrir conversa" a partir de outro lead com o mesmo telefone reaproveita a conversa sem vinculá-la a esse lead.

## Onde está no código

- [ConversationService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/messaging/ConversationService.java): caixa, histórico, envio, responsável, encerrar e reabrir, janela de 24 h, iniciar conversa e marcar como lida.
- [Conversation](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/messaging/Conversation.java): uma conversa por contato, não lidas e cálculo da janela.
- Responsável: coluna `assignee_id` em [V14__responsavel_pela_conversa.sql](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V14__responsavel_pela_conversa.sql), `PUT /api/conversations/{id}/assignee` e [conversation-assignee.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/inbox/components/conversation-assignee.tsx).
- Abas: `GET /api/conversations?filter=OPEN|MINE|CLOSED`, `GET /api/conversations/counts`, o índice de [V15__abas_do_atendimento.sql](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V15__abas_do_atendimento.sql) e [conversation-list.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/inbox/components/conversation-list.tsx).
- Encerrar e reabrir: `PATCH /api/conversations/{id}/close` e `/reopen`, e [conversation-actions.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/inbox/components/conversation-actions.tsx).
- Presença e digitação: pacote [presence](https://github.com/jonasmarquesdev/vaultra-crm-platform/tree/development/backend/src/main/java/com/vaultra/crm/messaging/presence) (`PUT /api/conversations/{id}/presence`, `DELETE .../presence/{tabId}` e o evento `conversation.presence`), [use-conversation-presence.ts](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/inbox/use-conversation-presence.ts) e [conversation-presence.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/inbox/components/conversation-presence.tsx).
- Linha "Lead · Consórcio · Recife, PE": [conversation-lead.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/inbox/components/conversation-lead.tsx), com os dados de `GET /api/leads/{id}`.
- [Message](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/messaging/Message.java) e [MessageEnums](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/messaging/MessageEnums.java): tipos de mensagem e regras de status.
- [ConversationDtos](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/messaging/ConversationDtos.java): validações do envio.
- [WhatsAppWebhookService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/messaging/whatsapp/WhatsAppWebhookService.java): mensagem recebida, vínculo com lead e status de entrega.
- [WhatsAppSettingsController](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/messaging/whatsapp/WhatsAppSettingsController.java): configuração do número.
- [WhatsAppCloudApiGateway](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/messaging/whatsapp/WhatsAppCloudApiGateway.java): envio pela Cloud API da Meta.
- Telas: [features/inbox](https://github.com/jonasmarquesdev/vaultra-crm-platform/tree/development/frontend/src/features/inbox) e [whatsapp-settings-form.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/settings/components/whatsapp-settings-form.tsx).
- Testes: [WhatsAppIT](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/WhatsAppIT.java), [RealtimeIT](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/RealtimeIT.java), [PresenceBoardTest](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/messaging/presence/PresenceBoardTest.java) e [MessageStatusTest](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/messaging/MessageStatusTest.java).
- Contador do menu: [NavigationController](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/navigation/NavigationController.java) (`GET /api/navigation/counts`), [app-sidebar.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/shell/components/app-sidebar.tsx) e [NavigationIT](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/NavigationIT.java).
- Códigos de erro (para devs): `OUTSIDE_SERVICE_WINDOW`, `WHATSAPP_NOT_CONFIGURED`, `CONVERSATION_HAS_UNREAD_MESSAGES`, `LEAD_WITHOUT_PHONE`, `PHONE_NUMBER_IN_USE`, `ACCESS_TOKEN_REQUIRED`.
