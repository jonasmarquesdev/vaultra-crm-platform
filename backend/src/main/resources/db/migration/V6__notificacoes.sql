-- Notificações do sino: uma linha por destinatário. Guarda só o que a tela precisa para montar o texto (tipo, assunto,
-- detalhe e valor) e o registro que ela abre. Excluir o registro leva junto a notificação, que não teria para onde ir.

create table notifications (
    id              uuid primary key,
    tenant_id       uuid        not null references tenants (id),
    recipient_id    uuid        not null references users (id) on delete cascade,
    type            varchar(30) not null check (type in ('LEAD_CREATED', 'LEAD_ASSIGNED', 'FOLLOW_UP_DUE',
                                                         'CONVERSATION_STARTED', 'MESSAGE_FAILED', 'DEAL_WON',
                                                         'PAYMENT_FAILED')),
    subject         varchar(160),
    detail          varchar(255),
    amount          numeric(14, 2),
    lead_id         uuid references leads (id) on delete cascade,
    deal_id         uuid references deals (id) on delete cascade,
    follow_up_id    uuid references follow_ups (id) on delete cascade,
    conversation_id uuid references conversations (id) on delete cascade,
    -- Quando o fato aconteceu: numa tarefa, o prazo. created_at é quando a notificação foi gravada.
    occurred_at     timestamptz not null,
    read_at         timestamptz,
    created_at      timestamptz not null,
    updated_at      timestamptz not null
);
create index ix_notifications_recipient on notifications (tenant_id, recipient_id, occurred_at desc);
create index ix_notifications_unread on notifications (tenant_id, recipient_id) where read_at is null;

alter table notifications enable row level security;
create policy tenant_isolation on notifications
    using (tenant_id = app_current_tenant())
    with check (tenant_id = app_current_tenant());

-- Aviso de tarefa no prazo -----------------------------------------------------------------------------------------

-- Prazo já avisado. Comparar com due_at, em vez de guardar um "sim/não", faz a tarefa reagendada avisar de novo.
alter table follow_ups add column reminded_due_at timestamptz;
-- O que venceu antes desta versão não vira aviso: sem isto, cada pessoa receberia todo o atraso de uma vez.
update follow_ups set reminded_due_at = due_at where due_at <= now();
create index ix_follow_ups_reminder on follow_ups (due_at)
    where status = 'PENDING' and reminded_due_at is distinct from due_at;

-- As tarefas agendadas não têm empresa (RLS). Como na V5, funções SECURITY DEFINER devolvem o mínimo: quais empresas
-- têm aviso a gerar e quando vence a próxima tarefa. O aviso em si é gravado com a empresa definida na transação.
create function app_tenants_with_due_follow_ups(p_now timestamptz) returns setof uuid
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select distinct tenant_id from public.follow_ups
    where status = 'PENDING' and reminded_due_at is distinct from due_at and due_at <= p_now
$$;

create function app_next_follow_up_due(p_after timestamptz) returns timestamptz
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select min(due_at) from public.follow_ups
    where status = 'PENDING' and reminded_due_at is distinct from due_at and due_at > p_after
$$;

-- Limpeza diária das notificações antigas de todas as empresas.
create function app_purge_old_notifications(p_created_before timestamptz) returns bigint
    language sql
    security definer
    set search_path = pg_catalog, public
as $$
    with deleted as (
        delete from public.notifications where created_at < p_created_before returning 1
    )
    select count(*) from deleted
$$;

revoke execute on function app_tenants_with_due_follow_ups(timestamptz), app_next_follow_up_due(timestamptz),
    app_purge_old_notifications(timestamptz) from public;
grant execute on function app_tenants_with_due_follow_ups(timestamptz), app_next_follow_up_due(timestamptz),
    app_purge_old_notifications(timestamptz) to vaultra_app;
