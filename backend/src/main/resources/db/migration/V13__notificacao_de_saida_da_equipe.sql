-- Novo tipo de notificação: alguém saiu da equipe por conta própria (POST /api/auth/leave-team).

alter table notifications drop constraint notifications_type_check;
alter table notifications add constraint notifications_type_check
    check (type in ('LEAD_CREATED', 'LEAD_ASSIGNED', 'FOLLOW_UP_DUE', 'CONVERSATION_STARTED', 'MESSAGE_FAILED', 'DEAL_WON',
                    'PAYMENT_FAILED', 'MEMBER_LEFT'));
