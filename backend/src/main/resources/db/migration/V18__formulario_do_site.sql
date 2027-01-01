-- Captura de leads pelo site: um formulário por empresa, colado no site dela.
--
-- A chave vai no código do site, então não é segredo: ela só diz de qual empresa é o envio. Quem decide se ele é aceito
-- é a lista de domínios.

create table site_forms (
    id              uuid primary key,
    tenant_id       uuid           not null references tenants (id),
    public_key      varchar(40)    not null,
    -- Sem "www.", que é aceito junto. Domínios com acento ficam na forma que o navegador envia (xn--...).
    allowed_domains varchar(253)[] not null,
    active          boolean        not null default true,
    created_at      timestamptz    not null,
    updated_at      timestamptz    not null,
    constraint ux_site_forms_tenant unique (tenant_id),
    constraint ux_site_forms_key unique (public_key)
);

alter table site_forms enable row level security;
create policy tenant_isolation on site_forms
    using (tenant_id = app_current_tenant())
    with check (tenant_id = app_current_tenant());

-- Envio do site, sem login: descobre a empresa pela chave. Como na V5: SECURITY DEFINER, search_path fixo e só o id.
create function app_tenant_of_site_form(p_public_key text) returns uuid
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select tenant_id from public.site_forms where public_key = p_public_key
$$;

revoke execute on function app_tenant_of_site_form(text) from public;
grant execute on function app_tenant_of_site_form(text) to vaultra_app;

-- Cada envio fica no histórico do lead, sem autor: quem escreveu foi ele.
alter table interactions drop constraint interactions_type_check;
alter table interactions add constraint interactions_type_check
    check (type in ('MEETING', 'CALL', 'WHATSAPP', 'EMAIL', 'NOTE', 'SUPPORT', 'WEBSITE'));

-- Novo tipo de notificação: quem já é lead enviou o formulário de novo.
alter table notifications drop constraint notifications_type_check;
alter table notifications add constraint notifications_type_check
    check (type in ('LEAD_CREATED', 'LEAD_RETURNED', 'LEAD_ASSIGNED', 'FOLLOW_UP_DUE', 'CONVERSATION_STARTED',
                    'CONVERSATION_ASSIGNED', 'MESSAGE_FAILED', 'DEAL_WON', 'PAYMENT_FAILED', 'MEMBER_LEFT'));
