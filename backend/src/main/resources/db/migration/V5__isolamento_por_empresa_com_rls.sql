-- Row-Level Security (RLS): segunda camada do isolamento entre empresas.
--
-- A primeira camada continua na aplicação: toda consulta filtra por tenant_id. Com o RLS, o próprio PostgreSQL
-- esconde e recusa linhas de outra empresa, mesmo que uma consulta esqueça esse filtro.
--
-- Como funciona:
--  * A API conecta com o papel vaultra_app, que não é dono das tabelas nem tem BYPASSRLS, então as políticas valem
--    para ele. As migrations continuam rodando com o dono das tabelas (FLYWAY_USERNAME), que não é afetado.
--  * No início de cada transação a API executa set_config('app.tenant_id', <empresa do JWT>, true). O valor é local
--    à transação, o que funciona com o PgBouncer do Neon em modo transação.
--  * Sem empresa definida, as tabelas protegidas aparecem vazias e não aceitam gravação (falha fechada).
--  * Fluxos sem JWT (login, refresh token, webhooks) descobrem a empresa por funções SECURITY DEFINER que devolvem
--    só o tenant_id. Depois disso o fluxo segue com a empresa definida, sujeito às mesmas políticas.

-- 1. Papel da aplicação --------------------------------------------------------------------------------------------

-- Criado sem login para a senha não ficar em migration. Para liberar o acesso (ver README):
--   alter role vaultra_app with login password '<senha>';
do $$
begin
    if not exists (select 1 from pg_roles where rolname = 'vaultra_app') then
        create role vaultra_app nologin nosuperuser nobypassrls;
    end if;
end
$$;

grant usage on schema public to vaultra_app;
-- Só DML: sem TRUNCATE (que ignora o RLS) e sem DDL.
grant select, insert, update, delete on all tables in schema public to vaultra_app;
revoke all on table flyway_schema_history from vaultra_app;
-- Tabelas criadas por migrations futuras recebem as mesmas permissões. Toda tabela nova com tenant_id também
-- precisa de RLS e política (o teste RowLevelSecurityIT confere).
alter default privileges in schema public grant select, insert, update, delete on tables to vaultra_app;

-- 2. Empresa da transação ------------------------------------------------------------------------------------------

-- Depois de um set_config local, a variável volta como '' (e não NULL) nas transações seguintes da mesma conexão.
create or replace function app_current_tenant() returns uuid
    language sql
    stable
as $$
    select nullif(current_setting('app.tenant_id', true), '')::uuid
$$;

-- 3. Políticas -----------------------------------------------------------------------------------------------------
-- USING filtra leituras, atualizações e exclusões; WITH CHECK recusa gravar linha de outra empresa.
-- stripe_events não tem tenant_id (idempotência global dos webhooks) e fica fora.

alter table tenants enable row level security;
create policy tenant_isolation on tenants
    using (id = app_current_tenant())
    with check (id = app_current_tenant());

alter table users enable row level security;
create policy tenant_isolation on users
    using (tenant_id = app_current_tenant())
    with check (tenant_id = app_current_tenant());

alter table refresh_tokens enable row level security;
create policy tenant_isolation on refresh_tokens
    using (tenant_id = app_current_tenant())
    with check (tenant_id = app_current_tenant());

alter table pipeline_stages enable row level security;
create policy tenant_isolation on pipeline_stages
    using (tenant_id = app_current_tenant())
    with check (tenant_id = app_current_tenant());

alter table catalog_items enable row level security;
create policy tenant_isolation on catalog_items
    using (tenant_id = app_current_tenant())
    with check (tenant_id = app_current_tenant());

alter table leads enable row level security;
create policy tenant_isolation on leads
    using (tenant_id = app_current_tenant())
    with check (tenant_id = app_current_tenant());

alter table deals enable row level security;
create policy tenant_isolation on deals
    using (tenant_id = app_current_tenant())
    with check (tenant_id = app_current_tenant());

alter table follow_ups enable row level security;
create policy tenant_isolation on follow_ups
    using (tenant_id = app_current_tenant())
    with check (tenant_id = app_current_tenant());

alter table interactions enable row level security;
create policy tenant_isolation on interactions
    using (tenant_id = app_current_tenant())
    with check (tenant_id = app_current_tenant());

alter table whatsapp_channels enable row level security;
create policy tenant_isolation on whatsapp_channels
    using (tenant_id = app_current_tenant())
    with check (tenant_id = app_current_tenant());

alter table conversations enable row level security;
create policy tenant_isolation on conversations
    using (tenant_id = app_current_tenant())
    with check (tenant_id = app_current_tenant());

alter table messages enable row level security;
create policy tenant_isolation on messages
    using (tenant_id = app_current_tenant())
    with check (tenant_id = app_current_tenant());

-- 4. Consultas que atravessam empresas -----------------------------------------------------------------------------
-- SECURITY DEFINER: rodam como o dono das tabelas (que não está sujeito às políticas) e devolvem só o tenant_id,
-- nunca a linha. search_path fixo para a função não resolver nomes em schemas controlados por outro papel.

-- Login (o e-mail identifica a empresa) e e-mail único na plataforma.
create function app_tenant_of_user_email(p_email text) returns uuid
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select tenant_id from public.users where lower(email) = lower(p_email)
$$;

-- Refresh e logout: o token identifica a sessão e, com ela, a empresa.
create function app_tenant_of_refresh_token(p_token_hash text) returns uuid
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select tenant_id from public.refresh_tokens where token_hash = p_token_hash
$$;

-- Webhooks do Stripe.
create function app_tenant_of_stripe_customer(p_customer_id text) returns uuid
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select id from public.tenants where stripe_customer_id = p_customer_id
$$;

-- Webhooks do WhatsApp e checagem de número já vinculado a outra empresa.
create function app_tenant_of_whatsapp_number(p_phone_number_id text) returns uuid
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select tenant_id from public.whatsapp_channels where phone_number_id = p_phone_number_id
$$;

-- Limpeza diária de refresh tokens expirados de todas as empresas (tarefa agendada, sem empresa definida).
create function app_purge_expired_refresh_tokens(p_expired_before timestamptz) returns bigint
    language sql
    security definer
    set search_path = pg_catalog, public
as $$
    with deleted as (
        delete from public.refresh_tokens where expires_at < p_expired_before returning 1
    )
    select count(*) from deleted
$$;

revoke execute on function app_tenant_of_user_email(text), app_tenant_of_refresh_token(text),
    app_tenant_of_stripe_customer(text), app_tenant_of_whatsapp_number(text),
    app_purge_expired_refresh_tokens(timestamptz) from public;
grant execute on function app_tenant_of_user_email(text), app_tenant_of_refresh_token(text),
    app_tenant_of_stripe_customer(text), app_tenant_of_whatsapp_number(text),
    app_purge_expired_refresh_tokens(timestamptz) to vaultra_app;
