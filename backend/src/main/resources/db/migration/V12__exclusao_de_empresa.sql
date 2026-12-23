-- Exclusão de empresa em duas etapas: o administrador a arquiva, e ela some para a equipe; depois do prazo (na API,
-- Tenant.RETENTION) a tarefa diária apaga os dados. Até lá, um administrador pode restaurá-la.

-- Nulo = em uso.
alter table tenants add column archived_at timestamptz;

-- As funções da V8, V10 e V11 passam a considerar a empresa arquivada. Nela só os administradores entram, para poder
-- restaurar. Login: ela fica por último, para quem participa de outra cair na que está em uso.
create or replace function app_login_tenant_of_email(p_email text) returns uuid
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select m.tenant_id
    from public.memberships m
    join public.users u on u.id = m.user_id
    join public.tenants t on t.id = m.tenant_id
    where lower(u.email) = lower(p_email) and m.active and (t.archived_at is null or m.role = 'ADMIN_EMPRESA')
    order by (t.archived_at is not null), m.last_login_at desc nulls last, m.created_at, m.tenant_id
    limit 1
$$;

-- Nova coluna na resposta: recriar exige conceder a permissão de novo.
drop function app_active_tenants_of_user(uuid);
create function app_active_tenants_of_user(p_user_id uuid)
    returns table (tenant_id uuid, name varchar, city varchar, state varchar, role varchar, archived_at timestamptz)
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select t.id, t.name, t.city, t.state, m.role, t.archived_at
    from public.memberships m
    join public.tenants t on t.id = m.tenant_id
    where m.user_id = p_user_id and m.active and (t.archived_at is null or m.role = 'ADMIN_EMPRESA')
    order by lower(t.name), t.id
$$;

-- Quem só participa de empresas arquivadas também pode abrir outra pelo cadastro público.
create or replace function app_account_without_tenant(p_email text)
    returns table (user_id uuid, password_hash varchar)
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select u.id, u.password_hash
    from public.users u
    where lower(u.email) = lower(p_email)
      and not exists (select 1
                      from public.memberships m
                      join public.tenants t on t.id = m.tenant_id
                      where m.user_id = u.id and m.active and t.archived_at is null)
$$;

create or replace function app_pending_tenants_of_admin(p_user_id uuid) returns bigint
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select count(*)
    from public.memberships m
    join public.tenants t on t.id = m.tenant_id
    where m.user_id = p_user_id and m.active and m.role = 'ADMIN_EMPRESA' and t.subscription_status = 'INCOMPLETE'
      and t.archived_at is null
$$;

-- Tarefa diária, sem empresa definida: só os ids. Os dados são apagados com a empresa definida na transação, sob o RLS.
create function app_tenants_archived_until(p_archived_until timestamptz) returns setof uuid
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select id from public.tenants where archived_at <= p_archived_until
$$;

revoke execute on function app_active_tenants_of_user(uuid), app_tenants_archived_until(timestamptz) from public;
grant execute on function app_active_tenants_of_user(uuid), app_tenants_archived_until(timestamptz) to vaultra_app;
