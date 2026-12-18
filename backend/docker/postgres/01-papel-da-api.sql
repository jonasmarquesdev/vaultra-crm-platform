-- Papel com que a API conecta no banco local (DATABASE_USERNAME). Ele está sujeito ao Row-Level Security; as
-- permissões e as políticas vêm da migration V5, que roda com o dono das tabelas (vaultra).
--
-- O Postgres do docker compose executa este arquivo só na criação do volume. Com um volume que já existia, rode
-- na pasta backend:
--   docker compose exec -T postgres psql -U vaultra -d vaultra < docker/postgres/01-papel-da-api.sql
-- Senha fixa só para desenvolvimento local. Em produção a senha é gerada e o papel é criado à parte (ver README).
do $$
begin
    if exists (select 1 from pg_roles where rolname = 'vaultra_app') then
        alter role vaultra_app with login password 'vaultra_app';
    else
        create role vaultra_app with login password 'vaultra_app';
    end if;
end
$$;
