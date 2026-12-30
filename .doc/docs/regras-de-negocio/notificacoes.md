---
title: Notificações
sidebar_position: 12
description: O que gera aviso no sino, quem recebe, o que cada notificação abre e por quanto tempo ela fica guardada.
---

# Notificações

O sino no topo do app avisa do que pede a atenção da pessoa. Cada usuário tem as próprias notificações: ninguém vê as de outra pessoa.

## O que gera notificação

| Aviso na tela | Valor | Quando | Quem recebe | O que abre |
|---|---|---|---|---|
| Novo lead cadastrado | `LEAD_CREATED` | Um número novo escreve e vira lead | Administradores (o lead nasce sem responsável) | A conversa |
| Um lead foi atribuído a você | `LEAD_ASSIGNED` | Outra pessoa cadastra um lead para você ou troca o responsável para você | O novo responsável | O lead |
| Chegou o prazo da tarefa | `FOLLOW_UP_DUE` | O horário de um [follow-up](./follow-ups.md) pendente chega | O responsável pela tarefa | A aba Atrasados |
| Nova conversa | `CONVERSATION_STARTED` | Um lead já cadastrado escreve pela primeira vez | O responsável pela conversa, que é o do lead | A conversa |
| Uma conversa foi atribuída a você | `CONVERSATION_ASSIGNED` | Um administrador passa a conversa para você, no Atendimento | O novo responsável | A conversa |
| Mensagem não enviada | `MESSAGE_FAILED` | O WhatsApp recusa uma mensagem da equipe | O responsável pela conversa | A conversa |
| Negócio ganho | `DEAL_WON` | Uma oportunidade entra numa etapa do tipo Ganho | Administradores | A oportunidade |
| Pagamento da assinatura recusado | `PAYMENT_FAILED` | A assinatura passa para Pagamento pendente | Administradores | A tela Assinatura |
| Uma pessoa saiu da equipe | `MEMBER_LEFT` | Alguém usa a opção [Sair desta empresa](./equipe-perfis-e-acesso.md#sair-de-uma-empresa) | Administradores | A tela Equipe |

### Regras de envio

- **Sem responsável, ou com o responsável desativado, o aviso vai para todos os administradores ativos.**
- Ninguém é avisado do que fez. O administrador que ganha um negócio não recebe o aviso, mas os outros administradores recebem. Quem cadastra ou assume um lead para si também não é avisado, nem quem assume uma conversa respondendo.
- O lead e a conversa mudam de responsável juntos, mas sai um aviso só: o do lugar em que a troca foi feita.
- Um contato novo que vira lead gera um aviso só, e não um de lead e outro de conversa.
- As mensagens seguintes de uma conversa não geram notificação, nem quando reabrem uma conversa encerrada. Para elas existe o contador do [Atendimento](./atendimento-whatsapp.md) no menu.
- Quando a mensagem falha na hora do envio, quem enviou não é avisado pelo sino, porque a tela já mostra o erro; se o responsável for outra pessoa, ele é avisado. Quando a recusa do WhatsApp chega depois, o responsável é avisado, mesmo que ele tenha enviado.
- Negócio ganho e pagamento recusado avisam só na mudança: editar uma oportunidade já ganha ou receber outro aviso da mesma cobrança não repete a notificação.
- A saída da equipe avisa só quando a própria pessoa sai. Desativar alguém na tela Equipe não gera notificação, nem para os outros administradores.
- A tarefa avisa uma vez por prazo. Reagendar faz avisar de novo no novo horário. Uma tarefa concluída antes do prazo não avisa, e uma criada com prazo já vencido avisa em seguida.

## O sino

- O ponto dourado aparece enquanto houver notificação não lida.
- A lista mostra da mais recente para a mais antiga, 20 por vez. "Carregar anteriores" traz as demais.
- Clicar numa notificação abre o registro e a marca como lida. "Marcar todas como lidas" limpa tudo de uma vez.
- Abrir a lista, sozinho, não marca nada como lido.
- A leitura vale para todas as abas e aparelhos da pessoa.
- O sino é da empresa ativa. Quem participa de [várias empresas](./equipe-perfis-e-acesso.md#várias-empresas) só vê as notificações das outras ao trocar para elas.

## Aviso rápido

- Com o CRM aberto, a notificação também aparece por alguns segundos no canto da tela, com o botão "Ver".
- Com a lista do sino aberta, o aviso rápido não aparece: a notificação entra direto na lista.
- O aviso "Novo lead cadastrado" também aparece para vendedores e atendentes, porque um lead do WhatsApp chega sem responsável e toda a equipe pode atender. Para eles é só o aviso rápido: não entra no sino, e quem estava com o CRM fechado encontra o lead na lista de [Leads](./leads.md#lista-ao-vivo).
- Quem estava com o CRM fechado encontra as notificações no sino quando voltar.

## Por quanto tempo fica guardada

- As notificações são apagadas 90 dias depois de criadas, lidas ou não.
- Excluir o lead, a tarefa, a conversa ou a oportunidade exclui as notificações sobre ela.

## Limitações atuais

- O canal é só o app. Não há e-mail, push nem notificação do navegador.
- Não dá para escolher quais avisos receber nem silenciar por um período.
- O aviso da tarefa pode levar até 30 segundos depois do horário.
- Se a API estiver fora do ar no horário da tarefa, o aviso sai quando ela voltar.
- Uma notificação antiga continua no sino de quem a recebeu mesmo que o lead passe para outra pessoa. Se a pessoa não puder mais ver o registro, ele responde "não encontrado".

## Onde está no código

- Destinatários, leitura e limpeza: [NotificationService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/notification/NotificationService.java). Tipos: [NotificationType](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/notification/NotificationType.java).
- API: [NotificationController](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/notification/NotificationController.java) (`GET /api/notifications`, `GET .../unread-count`, `POST .../{id}/read` e `POST .../read-all`).
- O que dispara cada aviso: [LeadService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/lead/LeadService.java), [DealService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/deal/DealService.java), [ConversationNotifier](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/messaging/ConversationNotifier.java), [FollowUpReminders](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/followup/FollowUpReminders.java), [StripeWebhookService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/billing/StripeWebhookService.java) e [AuthService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/auth/AuthService.java) (saída da equipe).
- Tabela: [V6__notificacoes.sql](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V6__notificacoes.sql). Um tipo novo precisa entrar também na restrição `notifications_type_check`, em outra migration, como na [V14](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V14__responsavel_pela_conversa.sql).
- Telas: [features/notifications](https://github.com/jonasmarquesdev/vaultra-crm-platform/tree/development/frontend/src/features/notifications) (textos e destinos em `presentation.ts`).
- Testes: [NotificationIT](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/NotificationIT.java) e [RealtimeIT](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/RealtimeIT.java).
