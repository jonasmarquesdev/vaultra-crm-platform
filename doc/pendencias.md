# Pendências — Vaultra CRM

Problemas encontrados no teste ponta a ponta do frontend contra o backend (14/12/2026) que **não** foram
corrigidos. O que foi corrigido nesse teste está no commit `6cd137a`. Limitações de arquitetura já conhecidas
estão em [arquitetura.md](arquitetura.md#9-limitações-conhecidas-do-mvp).

## Bugs

### 1. Backend registra ERROR quando um cliente SSE cai de forma abrupta

- **Onde:** `RealtimeHub.heartbeat()` em
  [RealtimeHub.java](../backend/src/main/java/com/vaultra/crm/realtime/RealtimeHub.java).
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
  [conversation-list.tsx](../frontend/src/features/inbox/components/conversation-list.tsx) (`formatRelative`).
- **O que acontece:** o texto "há 7 segundos" fica congelado até chegar uma mensagem nova ou a lista ser
  recarregada.
- **Sugestão:** um hook que re-renderiza a lista a cada 30–60 s (ex.: `useNow(30_000)`).

## Ajustes de interface

### 3. "Abrir conversa" quebra em duas linhas no menu de ações do lead

- **Onde:** `DropdownMenuContent` em [leads-table.tsx](../frontend/src/features/leads/components/leads-table.tsx).
- **Sugestão:** largura mínima no menu (ex.: `className="min-w-40"`) ou `whitespace-nowrap` nos itens.

### 4. Telefone sem máscara na edição do lead

- **Onde:** `leadToFormValues` em [schemas.ts](../frontend/src/features/leads/schemas.ts).
- **O que acontece:** a lista mostra `+55 (21) 97777-6666`, mas o formulário de edição mostra `+5521977776666`.
  Funciona, mas é inconsistente.
- **Sugestão:** usar `formatPhone` ao preencher o formulário. `toLeadRequest` já remove tudo que não é dígito.

## Funcionalidades ausentes

### 5. Não há como renomear membro nem trocar e-mail

- **Nome:** o backend já aceita `PATCH /api/team/{id}` com `name` (`UpdateMemberRequest`), mas a tela Equipe só
  edita perfil e ativo. Ao adicionar o campo, invalidar também o cache `teamKeys.options` (os selects de
  responsável guardam a lista por 5 min).
- **E-mail:** não existe endpoint para alterar o e-mail (login) de um usuário.

### 6. Não é possível remover o responsável de um lead

- **Onde:** `LeadService.update` em [LeadService.java](../backend/src/main/java/com/vaultra/crm/lead/LeadService.java).
- **O que acontece:** na edição, `ownerId` nulo mantém o responsável atual; no cadastro, vira o próprio usuário.
  Só leads que chegam pelo WhatsApp ficam sem responsável. O formulário já reflete essa regra.
- **Decidir:** se o admin deve poder devolver um lead ao "sem responsável" (exigiria distinguir "não alterar" de
  "remover" na API).

## Comportamentos a confirmar com produto

### 7. Dashboard do vendedor conta leads sem responsável

- **Onde:** `DashboardService` em
  [DashboardService.java](../backend/src/main/java/com/vaultra/crm/dashboard/DashboardService.java).
- **O que acontece:** o KPI "Leads" do vendedor soma os leads dele **e** os sem responsável. É coerente com a
  listagem (o vendedor vê os dois), mas pode parecer que ele tem mais leads do que tem.
- **Decidir:** manter, ou separar em "Meus leads" e "Sem responsável".

## Dependências

### 8. Confirmar o suporte do Spring Boot 3.5

- O backend usa Spring Boot **3.5.16**. Confirmar se a versão ainda recebe correções no suporte OSS e, se não,
  planejar a atualização (o Overview pede Spring Boot 3.x).
