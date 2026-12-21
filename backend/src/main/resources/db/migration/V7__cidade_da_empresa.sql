-- Cidade da empresa, exibida sob o nome na barra lateral ("São Paulo, SP"). Opcional, mas cidade e UF andam juntas.

alter table tenants
    add column city  varchar(80),
    add column state varchar(2),
    add constraint ck_tenants_location check ((city is null) = (state is null));
