-- Cargo da pessoa na empresa ("Gestora comercial"). Opcional e só informativo: o acesso continua vindo do perfil (role).
-- Fica no vínculo, porque a mesma pessoa pode ter cargos diferentes em cada empresa.

alter table memberships add column job_title varchar(60);
