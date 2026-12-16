-- Pós-venda e retenção: histórico de interações e tarefas recorrentes de acompanhamento.
-- Cliente = lead com oportunidade em etapa "Fechado Ganho" (ou marcado com status CUSTOMER); não há tabela própria.

-- Interações registradas pela equipe (reunião, ligação, nota...). As mensagens do WhatsApp não são copiadas:
-- a linha do tempo as lê direto das conversas vinculadas ao lead.
create table if not exists interactions (
    id          uuid primary key,
    tenant_id   uuid        not null references tenants (id),
    lead_id     uuid        not null references leads (id) on delete cascade,
    author_id   uuid references users (id),
    type        varchar(12) not null check (type in ('MEETING', 'CALL', 'WHATSAPP', 'EMAIL', 'NOTE', 'SUPPORT')),
    summary     text        not null,
    occurred_at timestamptz not null,
    created_at  timestamptz not null,
    updated_at  timestamptz not null
);
create index if not exists ix_interactions_lead on interactions (tenant_id, lead_id, occurred_at desc);

-- Tarefas de acompanhamento reaproveitam os follow-ups, com tipo e recorrência.
alter table follow_ups add column if not exists kind varchar(12) not null default 'FOLLOW_UP'
    check (kind in ('FOLLOW_UP', 'REVIEW', 'RENEWAL', 'CHECK_IN'));
alter table follow_ups add column if not exists recurrence varchar(12) not null default 'NONE'
    check (recurrence in ('NONE', 'MONTHLY', 'QUARTERLY', 'SEMIANNUAL', 'ANNUAL'));
-- Ocorrência anterior de uma tarefa recorrente. O índice único impede gerar duas "próximas" para a mesma tarefa
-- (ex.: concluir, reabrir e concluir de novo).
alter table follow_ups add column if not exists previous_id uuid references follow_ups (id) on delete set null;
create unique index if not exists ux_follow_ups_previous on follow_ups (previous_id) where previous_id is not null;
