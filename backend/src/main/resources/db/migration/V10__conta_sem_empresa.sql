-- Cadastro público de quem já tem conta, mas não está ativo em nenhuma empresa: sem isto a pessoa ficaria sem saída,
-- porque o login é recusado e o e-mail já está em uso.

-- Como na V8, só o mínimo e só no caso necessário. O hash serve para a API conferir a senha, porque o RLS esconde a
-- conta de quem não está em nenhuma empresa. Para os demais e-mails não vem nenhuma linha.
create function app_account_without_tenant(p_email text)
    returns table (user_id uuid, password_hash varchar)
    language sql
    stable
    security definer
    set search_path = pg_catalog, public
as $$
    select u.id, u.password_hash
    from public.users u
    where lower(u.email) = lower(p_email)
      and not exists (select 1 from public.memberships m where m.user_id = u.id and m.active)
$$;

revoke execute on function app_account_without_tenant(text) from public;
grant execute on function app_account_without_tenant(text) to vaultra_app;
