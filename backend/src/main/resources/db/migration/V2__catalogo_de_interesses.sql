-- Catálogo de interesses/serviços de cada empresa (o que o lead procura: planejamento, investimentos, BPO...).
-- Idempotente: IF NOT EXISTS em tudo e carga inicial só para empresas ainda sem catálogo.

create table if not exists catalog_items (
    id         uuid primary key,
    tenant_id  uuid        not null references tenants (id),
    name       varchar(80) not null,
    position   integer     not null,
    active     boolean     not null default true,
    created_at timestamptz not null,
    updated_at timestamptz not null
);
-- Nome único por empresa, sem diferenciar maiúsculas.
create unique index if not exists ux_catalog_items_name on catalog_items (tenant_id, lower(name));
create index if not exists ix_catalog_items_tenant on catalog_items (tenant_id, position);

-- Interesse principal do lead. Itens não são excluídos, só desativados, então o vínculo nunca quebra.
alter table leads add column if not exists interest_id uuid references catalog_items (id);
create index if not exists ix_leads_tenant_interest on leads (tenant_id, interest_id);

-- Empresas já cadastradas recebem o catálogo padrão ("Misto", o mesmo de CatalogPreset.MISTO),
-- editável depois em Configurações > Serviços.
insert into catalog_items (id, tenant_id, name, position, active, created_at, updated_at)
select gen_random_uuid(), t.id, item.name, item.position, true, now(), now()
from tenants t
cross join (values ('Planejamento financeiro', 0),
                   ('Investimentos', 1),
                   ('Previdência privada', 2),
                   ('Seguros', 3),
                   ('Consórcio', 4),
                   ('BPO financeiro', 5)) as item (name, position)
where not exists (select 1 from catalog_items c where c.tenant_id = t.id);
