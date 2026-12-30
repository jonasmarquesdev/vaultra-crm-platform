-- Profissão (ou ramo, no caso de empresa) e cidade do lead, exibidas sob o nome: "Arquiteta · Recife, PE". Opcionais, mas
-- cidade e UF andam juntas, como na empresa (V7).

alter table leads
    add column occupation varchar(80),
    add column city       varchar(80),
    add column state      varchar(2),
    add constraint ck_leads_location check ((city is null) = (state is null));
