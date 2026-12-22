---
sidebar_label: Pendências
sidebar_position: 5
description: Bugs, ajustes e decisões de produto encontrados nos testes e ainda não resolvidos.
---

# Pendências — Vaultra CRM

Problemas encontrados no teste ponta a ponta do frontend contra o backend (14/12/2026) que **não** foram
corrigidos. O que foi corrigido nesse teste está no commit `6cd137a`. Limitações de arquitetura já conhecidas
estão em [arquitetura.md](./tecnico/arquitetura.md#9-limitações-conhecidas-do-mvp).

Os itens 9 a 17 apareceram ao documentar as [regras de negócio](./regras-de-negocio/visao-geral.md) (17/12/2026).
Foram lidos no código e ainda não foram reproduzidos na tela: estão em
[Prováveis bugs nas regras de negócio](#prováveis-bugs-nas-regras-de-negócio).

## Bugs

### 1. Backend registra ERROR quando um cliente SSE cai de forma abrupta

- **Onde:** `RealtimeHub.heartbeat()` em
  [RealtimeHub.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/realtime/RealtimeHub.java).
- **O que acontece:** o heartbeat (a cada 25 s) escreve numa conexão que o cliente já derrubou. O `RealtimeHub`
  captura a `IOException` e remove o emitter, mas o Spring/Tomcat ainda registra
  `Servlet.service() for servlet [dispatcherServlet] threw exception` com o stack trace completo.
- **Impacto:** nada quebra, mas em produção cada aba fechada sem encerrar a conexão gera um ERROR no log,
  poluindo alertas e monitoramento.
- **Como reproduzir:** abrir `GET /api/realtime/stream` (ou via BFF), matar o cliente sem fechar a conexão e
  esperar até 25 s.
- **Sugestão:** tratar a desconexão do cliente (`AsyncRequestNotUsableException` / `IOException` de conexão
  abortada) no `ApiExceptionHandler` sem log de erro, e cobrir com um teste em `RealtimeIT`.

### 2. Tempo relativo do Atendimento não se atualiza sozinho

- **Onde:** lista de conversas,
  [conversation-list.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/inbox/components/conversation-list.tsx) (`formatRelative`).
- **O que acontece:** o texto "há 7 segundos" fica congelado até chegar uma mensagem nova ou a lista ser
  recarregada.
- **Sugestão:** um hook que re-renderiza a lista a cada 30–60 s (ex.: `useNow(30_000)`).

## Ajustes de interface

### 3. "Abrir conversa" quebra em duas linhas no menu de ações do lead

- **Onde:** `DropdownMenuContent` em [leads-table.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/leads/components/leads-table.tsx).
- **Sugestão:** largura mínima no menu (ex.: `className="min-w-40"`) ou `whitespace-nowrap` nos itens.

### 4. Telefone sem máscara na edição do lead

- **Onde:** `leadToFormValues` em [schemas.ts](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/leads/schemas.ts).
- **O que acontece:** a lista mostra `+55 (21) 97777-6666`, mas o formulário de edição mostra `+5521977776666`.
  Funciona, mas é inconsistente.
- **Sugestão:** usar `formatPhone` ao preencher o formulário. `toLeadRequest` já remove tudo que não é dígito.

## Funcionalidades ausentes

### 5. Não há como renomear uma pessoa nem trocar e-mail

- **Nome:** é da pessoa e aparece em todas as empresas de que ela participa, então o administrador de uma não pode
  alterá-lo: o `PATCH /api/team/{id}` só aceita perfil e ativo. Falta uma tela em que a própria pessoa edite os
  dados dela. Ao criá-la, invalidar também o cache `teamKeys.options` (os selects de responsável guardam a lista
  por 5 min).
- **E-mail:** não existe endpoint para alterar o e-mail (login) de um usuário.

### 6. Não é possível remover o responsável de um lead

- **Onde:** `LeadService.update` em [LeadService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/lead/LeadService.java).
- **O que acontece:** na edição, `ownerId` nulo mantém o responsável atual; no cadastro, vira o próprio usuário.
  Só leads que chegam pelo WhatsApp ficam sem responsável. O formulário já reflete essa regra.
- **Decidir:** se o admin deve poder devolver um lead ao "sem responsável" (exigiria distinguir "não alterar" de
  "remover" na API).

## Comportamentos a confirmar com produto

### 7. Dashboard do vendedor conta leads sem responsável

- **Onde:** `DashboardService` em
  [DashboardService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/dashboard/DashboardService.java).
- **O que acontece:** o KPI "Leads" do vendedor soma os leads dele **e** os sem responsável. É coerente com a
  listagem (o vendedor vê os dois), mas pode parecer que ele tem mais leads do que tem.
- **Decidir:** manter, ou separar em "Meus leads" e "Sem responsável".

## Dependências

### 8. Confirmar o suporte do Spring Boot 3.5

- O backend usa Spring Boot **3.5.16**. Confirmar se a versão ainda recebe correções no suporte OSS e, se não,
  planejar a atualização (o Overview pede Spring Boot 3.x).

## Prováveis bugs nas regras de negócio

### 9. Editar um registro cujo responsável foi desativado falha

- **Onde:** `resolveOwner` em
  [LeadService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/lead/LeadService.java)
  e [DealService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/deal/DealService.java),
  `resolveAssignee` em
  [FollowUpService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/followup/FollowUpService.java).
- **O que acontece:** o responsável só é aceito se estiver ativo, e a validação roda mesmo quando ele não muda.
  Os formulários reenviam o responsável atual (`leadToFormValues`, `dealToFormValues`, `followUpToFormValues`).
  Depois que um membro é desativado, qualquer edição de lead, oportunidade ou follow-up dele retorna
  "Responsável não encontrado" até alguém trocar o responsável.
- **Sugestão:** exigir usuário ativo só quando o responsável muda.

### 10. Recorrência perde o dia original do mês

- **Onde:** `Recurrence.next` em
  [Recurrence.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/followup/Recurrence.java).
- **O que acontece:** a próxima data soma meses (`plusMonths`) ao vencimento anterior. Uma tarefa mensal de
  31/01 vai para 28/02 e, daí em diante, fica no dia 28.
- **Sugestão:** calcular a partir do primeiro vencimento da série e usar o último dia do mês só quando o dia
  original não existir.

### 11. Reabrir uma tarefa recorrente deixa duas pendentes

- **Onde:** `complete` e `reopen` em
  [FollowUpService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/followup/FollowUpService.java).
- **O que acontece:** concluir cria a próxima ocorrência. Reabrir devolve a tarefa a pendente, mas a próxima
  continua lá. Concluir de novo não cria uma terceira (`existsByPreviousId`), mas até lá há duas pendentes.
- **Sugestão:** ao reabrir, excluir a próxima ocorrência se ela ainda estiver pendente, ou avisar na tela.

### 12. Limite do catálogo conta itens desativados

- **Onde:** `CatalogService.create` em
  [CatalogService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/catalog/CatalogService.java).
- **O que acontece:** o limite usa `countByTenantId`, que conta ativos e inativos, mas a mensagem diz
  "Desative ou renomeie um item existente". Desativar não libera vaga.
- **Sugestão:** contar só os ativos (e validar o limite também ao reativar), ou mudar a mensagem para pedir que
  se renomeie um item.

### 13. Mensagem pode passar de "Lida" para "Falhou"

- **Onde:** `MessageStatus.canTransitionTo` em
  [MessageEnums.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/messaging/MessageEnums.java).
- **O que acontece:** `FAILED` é aceito a partir de qualquer status. Um webhook de falha que chega fora de ordem
  troca "Lida" por "Falhou" na tela.
- **Sugestão:** aceitar `FAILED` só antes de `DELIVERED`.

### 14. Envio que falhou conta como último contato com o cliente

- **Onde:** `ConversationService.prepare` em
  [ConversationService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/messaging/ConversationService.java)
  e a consulta de
  [CustomerService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/customer/CustomerService.java).
- **O que acontece:** `registerOutbound` atualiza `last_message_at` antes do envio à Meta, e a data fica mesmo se
  o envio falhar. O pós-venda usa essa data como último contato, então mostra um contato que não aconteceu.
- **Sugestão:** atualizar a conversa só depois que a Meta aceitar o envio.

### 15. Admin rebaixado mantém o poder por até 15 minutos

- **Onde:** `TeamService.update` em
  [TeamService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/user/TeamService.java)
  e `@PreAuthorize` em
  [TeamController.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/user/TeamController.java).
- **O que acontece:** o perfil vem do JWT, que vale 15 min. Nesse intervalo, um admin rebaixado ainda pode
  rebaixar ou desativar o outro admin, e a empresa fica sem nenhum admin.
- **Sugestão:** conferir no banco o perfil de quem altera e impedir rebaixar ou desativar o último admin ativo.

### 16. Canal do WhatsApp desativado descarta as mensagens recebidas

- **Onde:** `processValue` em
  [WhatsAppWebhookService.java](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/messaging/whatsapp/WhatsAppWebhookService.java)
  e o texto do campo em
  [whatsapp-settings-form.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/settings/components/whatsapp-settings-form.tsx).
- **O que acontece:** sem canal ativo, o webhook registra um aviso e responde 200. A Meta não reenvia, e as
  mensagens do período se perdem. A tela diz "Desative para pausar envio e recebimento", o que sugere que elas
  chegariam depois.
- **Decidir:** gravar as mensagens mesmo com o canal desativado (bloqueando só o envio), ou deixar claro na tela
  que elas são descartadas.

### 17. Excluir uma oportunidade apaga os follow-ups dela sem aviso

- **Onde:** `follow_ups.deal_id` com `on delete cascade` em
  [V1__schema_inicial.sql](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/db/migration/V1__schema_inicial.sql);
  confirmação em
  [pipeline-board.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/pipeline/components/pipeline-board.tsx).
- **O que acontece:** os follow-ups ligados à oportunidade são apagados junto, e a confirmação só diz que a
  oportunidade será excluída.
- **Decidir:** desvincular os follow-ups (`on delete set null`, em uma migração nova) ou avisar na confirmação.
