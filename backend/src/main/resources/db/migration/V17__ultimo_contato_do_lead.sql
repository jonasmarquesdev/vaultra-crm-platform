-- Último contato com o lead: a interação registrada ou a mensagem de WhatsApp mais recente, ou o fechamento do primeiro
-- negócio ganho. Nulo se nada disso existe. Fica no banco para Leads e Clientes usarem o mesmo cálculo e para a lista de
-- leads poder ser ordenada por ele.
--
-- Roda com as permissões de quem chama, então o RLS continua valendo. A empresa é parâmetro para usar o índice das
-- interações, que começa por ela.

create function app_lead_last_contact(p_tenant_id uuid, p_lead_id uuid) returns timestamptz
    language sql
    stable
    set search_path = pg_catalog, public
as
$$
select greatest(
        (select max(i.occurred_at) from interactions i where i.tenant_id = p_tenant_id and i.lead_id = p_lead_id),
        (select max(c.last_message_at) from conversations c where c.tenant_id = p_tenant_id and c.lead_id = p_lead_id),
        (select min(coalesce(d.closed_at, d.updated_at))
         from deals d
         join pipeline_stages s on s.id = d.stage_id
         where d.tenant_id = p_tenant_id and d.lead_id = p_lead_id and s.type = 'WON'))
$$;
