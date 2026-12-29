-- Abas Abertas e Minhas do Atendimento: a lista e a contagem consultam só as conversas abertas, que são poucas perto do
-- histórico de encerradas.

create index ix_conversations_open on conversations (tenant_id, assignee_id) where status = 'OPEN';
