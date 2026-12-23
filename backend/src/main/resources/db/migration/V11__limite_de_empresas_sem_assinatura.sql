-- Limite de empresas aguardando ativação por administrador: o bloqueio por assinatura impede usar, mas não criar.

-- Empresas em que a pessoa é administradora e a assinatura nunca foi ativada. As canceladas já foram pagas um dia e não
-- contam. Atravessa empresas, então é SECURITY DEFINER como as da V8 e devolve só a quantidade.
create function app_pending_tenants_of_admin(p_user_id uuid) returns bigint
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select count(*)
    from public.memberships m
    join public.tenants t on t.id = m.tenant_id
    where m.user_id = p_user_id and m.active and m.role = 'ADMIN_EMPRESA' and t.subscription_status = 'INCOMPLETE'
$$;

revoke execute on function app_pending_tenants_of_admin(uuid) from public;
grant execute on function app_pending_tenants_of_admin(uuid) to vaultra_app;
