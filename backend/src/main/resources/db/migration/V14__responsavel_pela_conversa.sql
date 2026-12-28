-- Responsável pela conversa. Enquanto há lead, é a mesma pessoa responsável por ele. A coluna é própria porque a
-- conversa continua, sem lead, quando ele é excluído.

alter table conversations add column assignee_id uuid references users (id);

update conversations c
set assignee_id = l.owner_id
from leads l
where l.id = c.lead_id;

-- Novo tipo de notificação: um administrador passou a conversa para a pessoa.
alter table notifications drop constraint notifications_type_check;
alter table notifications add constraint notifications_type_check
    check (type in ('LEAD_CREATED', 'LEAD_ASSIGNED', 'FOLLOW_UP_DUE', 'CONVERSATION_STARTED', 'CONVERSATION_ASSIGNED',
                    'MESSAGE_FAILED', 'DEAL_WON', 'PAYMENT_FAILED', 'MEMBER_LEFT'));
