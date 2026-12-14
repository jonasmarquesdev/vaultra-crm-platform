-- Schema inicial do Vaultra CRM.
-- Multi-tenant em banco compartilhado: toda tabela de negócio tem tenant_id e os índices começam por ele.

create table tenants (
    id                     uuid primary key,
    name                   varchar(160) not null,
    timezone               varchar(40)  not null default 'America/Sao_Paulo',
    subscription_status    varchar(20)  not null,
    seat_limit             integer      not null default 1 check (seat_limit > 0),
    stripe_customer_id     varchar(64) unique,
    stripe_subscription_id varchar(64) unique,
    current_period_end     timestamptz,
    created_at             timestamptz  not null,
    updated_at             timestamptz  not null
);

create table users (
    id            uuid primary key,
    tenant_id     uuid         not null references tenants (id),
    name          varchar(120) not null,
    email         varchar(254) not null,
    password_hash varchar(100) not null,
    role          varchar(20)  not null check (role in ('ADMIN_EMPRESA', 'VENDEDOR', 'ATENDENTE')),
    active        boolean      not null default true,
    last_login_at timestamptz,
    created_at    timestamptz  not null,
    updated_at    timestamptz  not null
);
-- E-mail único na plataforma: o login não precisa informar a empresa.
create unique index ux_users_email on users (lower(email));
create index ix_users_tenant on users (tenant_id);

create table refresh_tokens (
    id         uuid primary key,
    user_id    uuid        not null references users (id) on delete cascade,
    tenant_id  uuid        not null references tenants (id),
    token_hash varchar(64) not null unique,
    expires_at timestamptz not null,
    revoked_at timestamptz,
    created_at timestamptz not null
);
create index ix_refresh_tokens_user on refresh_tokens (user_id);
create index ix_refresh_tokens_expires on refresh_tokens (expires_at);

create table pipeline_stages (
    id         uuid primary key,
    tenant_id  uuid        not null references tenants (id),
    name       varchar(80) not null,
    position   integer     not null,
    type       varchar(10) not null check (type in ('OPEN', 'WON', 'LOST')),
    created_at timestamptz not null,
    updated_at timestamptz not null
);
create index ix_pipeline_stages_tenant on pipeline_stages (tenant_id, position);

create table leads (
    id         uuid primary key,
    tenant_id  uuid         not null references tenants (id),
    owner_id   uuid references users (id),
    name       varchar(160) not null,
    phone      varchar(32),
    email      varchar(254),
    source     varchar(20)  not null,
    status     varchar(20)  not null,
    notes      text,
    created_at timestamptz  not null,
    updated_at timestamptz  not null
);
create index ix_leads_tenant_created on leads (tenant_id, created_at desc);
create index ix_leads_tenant_owner on leads (tenant_id, owner_id);
create index ix_leads_tenant_status on leads (tenant_id, status);
create index ix_leads_tenant_phone on leads (tenant_id, phone);

create table deals (
    id                  uuid primary key,
    tenant_id           uuid           not null references tenants (id),
    lead_id             uuid           not null references leads (id) on delete cascade,
    stage_id            uuid           not null references pipeline_stages (id),
    owner_id            uuid references users (id),
    title               varchar(160)   not null,
    value               numeric(14, 2) not null default 0 check (value >= 0),
    expected_close_date date,
    closed_at           timestamptz,
    created_at          timestamptz    not null,
    updated_at          timestamptz    not null
);
create index ix_deals_tenant_stage on deals (tenant_id, stage_id);
create index ix_deals_tenant_owner on deals (tenant_id, owner_id);
create index ix_deals_lead on deals (lead_id);

create table follow_ups (
    id           uuid primary key,
    tenant_id    uuid         not null references tenants (id),
    assignee_id  uuid         not null references users (id),
    lead_id      uuid references leads (id) on delete cascade,
    deal_id      uuid references deals (id) on delete cascade,
    title        varchar(160) not null,
    description  text,
    due_at       timestamptz  not null,
    status       varchar(10)  not null check (status in ('PENDING', 'DONE')),
    completed_at timestamptz,
    created_at   timestamptz  not null,
    updated_at   timestamptz  not null
);
-- Atende os filtros "hoje" e "atrasados" por responsável.
create index ix_follow_ups_tenant_assignee_due on follow_ups (tenant_id, assignee_id, status, due_at);
create index ix_follow_ups_lead on follow_ups (lead_id);

create table whatsapp_channels (
    id                     uuid primary key,
    tenant_id              uuid        not null unique references tenants (id),
    phone_number_id        varchar(40) not null unique,
    display_phone_number   varchar(32),
    business_account_id    varchar(40),
    access_token_encrypted text        not null,
    active                 boolean     not null default true,
    created_at             timestamptz not null,
    updated_at             timestamptz not null
);

create table conversations (
    id                   uuid primary key,
    tenant_id            uuid        not null references tenants (id),
    channel_id           uuid references whatsapp_channels (id),
    lead_id              uuid references leads (id) on delete set null,
    contact_wa_id        varchar(32) not null,
    contact_name         varchar(160),
    status               varchar(10) not null check (status in ('OPEN', 'CLOSED')),
    last_message_at      timestamptz,
    last_inbound_at      timestamptz,
    last_message_preview varchar(255),
    unread_count         integer     not null default 0,
    created_at           timestamptz not null,
    updated_at           timestamptz not null,
    constraint ux_conversations_contact unique (tenant_id, contact_wa_id)
);
create index ix_conversations_inbox on conversations (tenant_id, last_message_at desc nulls last);
create index ix_conversations_lead on conversations (lead_id);

create table messages (
    id              uuid primary key,
    tenant_id       uuid        not null references tenants (id),
    conversation_id uuid        not null references conversations (id) on delete cascade,
    direction       varchar(10) not null check (direction in ('INBOUND', 'OUTBOUND')),
    type            varchar(12) not null,
    body            text,
    external_id     varchar(128) unique,
    status          varchar(12) not null,
    error_message   varchar(500),
    sent_by_id      uuid references users (id),
    occurred_at     timestamptz not null,
    created_at      timestamptz not null,
    updated_at      timestamptz not null
);
create index ix_messages_history on messages (conversation_id, occurred_at desc);

create table stripe_events (
    id           varchar(255) primary key,
    type         varchar(100) not null,
    processed_at timestamptz  not null
);
