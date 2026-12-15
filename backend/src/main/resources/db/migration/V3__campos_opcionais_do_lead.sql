-- Poucos campos opcionais e fixos de qualificação no lead (sem construtor de campos personalizados).
-- As observações continuam na coluna "notes", que já existe.

-- Tipo de cliente: pessoa física ou jurídica.
alter table leads add column if not exists client_type varchar(2) check (client_type in ('PF', 'PJ'));

-- Patrimônio ou valor estimado que o lead pretende investir/contratar.
alter table leads add column if not exists estimated_value numeric(14, 2) check (estimated_value >= 0);

-- Prazo/urgência para decidir.
alter table leads add column if not exists timeframe varchar(20)
    check (timeframe in ('IMMEDIATE', 'UP_TO_3_MONTHS', 'UP_TO_12_MONTHS', 'NO_RUSH'));
