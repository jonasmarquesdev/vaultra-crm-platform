-- Vínculos: a mesma pessoa participa de várias empresas, com perfil e situação próprios em cada uma.
-- A tabela users passa a guardar só a identidade (nome, e-mail, senha), que não pertence a nenhuma empresa.

create table memberships (
    id            uuid primary key,
    tenant_id     uuid        not null references tenants (id),
    user_id       uuid        not null references users (id),
    role          varchar(20) not null check (role in ('ADMIN_EMPRESA', 'VENDEDOR', 'ATENDENTE')),
    -- Remover alguém da equipe desativa o vínculo. A linha fica: os registros antigos ainda mostram o nome da pessoa.
    active        boolean     not null default true,
    -- Última entrada nesta empresa, por login ou troca. O login abre a mais recente.
    last_login_at timestamptz,
    created_at    timestamptz not null,
    updated_at    timestamptz not null,
    constraint ux_memberships_person unique (tenant_id, user_id)
);
create index ix_memberships_user on memberships (user_id);

alter table memberships enable row level security;
create policy tenant_isolation on memberships
    using (tenant_id = app_current_tenant())
    with check (tenant_id = app_current_tenant());

-- Um vínculo para cada usuário atual, na empresa em que ele já estava.
insert into memberships (id, tenant_id, user_id, role, active, last_login_at, created_at, updated_at)
select gen_random_uuid(), tenant_id, id, role, active, last_login_at, created_at, updated_at
from users;

-- Identidade -------------------------------------------------------------------------------------------------------

-- Quem tem vínculo com a empresa da transação, ativo ou não, é visível para ela. Não há política de UPDATE nem de
-- DELETE: nome, e-mail e senha são da pessoa, e uma empresa não pode mudá-los para as outras.
drop policy tenant_isolation on users;
create policy visible_to_tenant on users for select
    using (exists (select 1
                   from memberships m
                   where m.user_id = users.id and m.tenant_id = app_current_tenant()));
create policy created_by_tenant on users for insert
    with check (app_current_tenant() is not null);

alter table users
    drop column tenant_id,
    drop column role,
    drop column active,
    drop column last_login_at;

-- Consultas que atravessam empresas --------------------------------------------------------------------------------
-- Como na V5: SECURITY DEFINER, search_path fixo e só o mínimo na resposta.

drop function app_tenant_of_user_email(text);

-- Login: a última empresa usada entre os vínculos ativos. Quem nunca entrou em nenhuma abre a mais antiga.
create function app_login_tenant_of_email(p_email text) returns uuid
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select m.tenant_id
    from public.memberships m
    join public.users u on u.id = m.user_id
    where lower(u.email) = lower(p_email) and m.active
    order by m.last_login_at desc nulls last, m.created_at, m.tenant_id
    limit 1
$$;

-- E-mail único na plataforma: cadastro de empresa e inclusão na equipe de quem já tem conta.
create function app_user_of_email(p_email text) returns uuid
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select id from public.users where lower(email) = lower(p_email)
$$;

-- Seletor de empresa: onde a pessoa pode entrar. A API só a chama com o id de quem está autenticado.
create function app_active_tenants_of_user(p_user_id uuid)
    returns table (tenant_id uuid, name varchar, city varchar, state varchar, role varchar)
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select t.id, t.name, t.city, t.state, m.role
    from public.memberships m
    join public.tenants t on t.id = m.tenant_id
    where m.user_id = p_user_id and m.active
    order by lower(t.name), t.id
$$;

-- Refresh token reapresentado (possível vazamento): encerra as sessões da pessoa em todas as empresas.
create function app_revoke_refresh_tokens_of_user(p_user_id uuid, p_revoked_at timestamptz) returns bigint
    language sql
    security definer
    set search_path = pg_catalog, public
as $$
    with revoked as (
        update public.refresh_tokens set revoked_at = p_revoked_at
        where user_id = p_user_id and revoked_at is null
        returning 1
    )
    select count(*) from revoked
$$;

revoke execute on function app_login_tenant_of_email(text), app_user_of_email(text), app_active_tenants_of_user(uuid),
    app_revoke_refresh_tokens_of_user(uuid, timestamptz) from public;
grant execute on function app_login_tenant_of_email(text), app_user_of_email(text), app_active_tenants_of_user(uuid),
    app_revoke_refresh_tokens_of_user(uuid, timestamptz) to vaultra_app;
