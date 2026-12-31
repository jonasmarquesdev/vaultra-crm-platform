package com.vaultra.crm.dashboard;

import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.dashboard.DashboardDtos.DashboardResponse;
import com.vaultra.crm.dashboard.DashboardDtos.InterestMetric;
import com.vaultra.crm.dashboard.DashboardDtos.StageMetric;
import com.vaultra.crm.dashboard.DashboardDtos.TeamMemberMetric;
import com.vaultra.crm.pipeline.StageType;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.tenant.Tenant;
import com.vaultra.crm.tenant.TenantRepository;
import com.vaultra.crm.user.Role;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Agregações do dashboard em SQL direto (JdbcClient): são leituras de relatório, sem necessidade de entidades.
 * Toda consulta filtra por {@code tenant_id}; para perfis não-admin também por responsável.
 * <p>
 * O filtro opcional de interesse restringe leads, oportunidades e follow-ups aos ligados a leads com aquele
 * interesse do catálogo. A quebra por interesse ({@code byInterest}) ignora esse filtro: ela é a comparação.
 * <p>
 * O período conta os leads pela data de cadastro e as oportunidades ganhas e perdidas pela data de fechamento.
 */
@Service
public class DashboardService {

    /** Como em Clientes, sem data de fechamento vale a última alteração. */
    private static final String CLOSED_IN_PERIOD = "coalesce(d.closed_at, d.updated_at) >= :since";

    private final JdbcClient jdbc;
    private final TenantRepository tenantRepository;

    public DashboardService(JdbcClient jdbc, TenantRepository tenantRepository) {
        this.jdbc = jdbc;
        this.tenantRepository = tenantRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResponse summary(AuthenticatedUser user, Integer days, UUID interestId) {
        UUID tenantId = user.tenantId();
        UUID ownerFilter = user.isAdmin() ? null : user.userId();
        Tenant tenant = tenantRepository.findById(tenantId).orElseThrow(() -> new NotFoundException("Empresa"));
        ZoneId zone = tenant.zoneId();
        Instant now = Instant.now();
        Instant startOfToday = tenant.startOfLastDays(1);
        Instant startOfTomorrow = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant();

        String leadOwner = ownerFilter == null ? "" : " and (owner_id = :owner or owner_id is null)";
        String dealOwner = ownerFilter == null ? "" : " and d.owner_id = :owner";
        String followUpOwner = ownerFilter == null ? "" : " and assignee_id = :owner";

        String leadInterest = interestId == null ? "" : " and interest_id = :interest";
        String dealInterest = interestId == null ? ""
                : " and exists (select 1 from leads li where li.id = d.lead_id and li.interest_id = :interest)";
        String followUpInterest = interestId == null ? ""
                : " and lead_id in (select li.id from leads li where li.tenant_id = :tenant and li.interest_id = :interest)";

        Map<String, Object> base = new HashMap<>();
        base.put("tenant", tenantId);
        if (ownerFilter != null) {
            base.put("owner", ownerFilter);
        }
        if (interestId != null) {
            base.put("interest", interestId);
        }
        if (days != null) {
            base.put("since", Timestamp.from(tenant.startOfLastDays(days)));
        }

        long totalLeads = count("select count(*) from leads where tenant_id = :tenant" + leadOwner + leadInterest, base);
        long newLeads = days == null ? totalLeads
                : count("select count(*) from leads where tenant_id = :tenant and created_at >= :since" + leadOwner
                        + leadInterest, base);
        String stagePeriod = days == null ? "" : " and (s.type = 'OPEN' or " + CLOSED_IN_PERIOD + ")";

        List<StageMetric> stages = jdbc.sql("""
                        select s.id, s.name, s.type, s.position, count(d.id) as total, coalesce(sum(d.value), 0) as amount
                        from pipeline_stages s
                        left join deals d on d.stage_id = s.id and d.tenant_id = s.tenant_id %s
                        where s.tenant_id = :tenant
                        group by s.id, s.name, s.type, s.position
                        order by s.position
                        """.formatted(dealOwner + dealInterest + stagePeriod))
                .params(base)
                .query((rs, rowNum) -> new StageMetric(
                        rs.getObject("id", UUID.class),
                        rs.getString("name"),
                        StageType.valueOf(rs.getString("type")),
                        rs.getInt("position"),
                        rs.getLong("total"),
                        rs.getBigDecimal("amount")))
                .list();

        long openDeals = sumCount(stages, StageType.OPEN);
        long wonDeals = sumCount(stages, StageType.WON);
        long lostDeals = sumCount(stages, StageType.LOST);
        double conversionRate = wonDeals + lostDeals == 0 ? 0 : (double) wonDeals / (wonDeals + lostDeals);

        long followUpsToday = count("""
                        select count(*) from follow_ups
                        where tenant_id = :tenant and status = 'PENDING' and due_at >= :start and due_at < :end"""
                        + followUpOwner + followUpInterest,
                with(with(base, "start", Timestamp.from(startOfToday)), "end", Timestamp.from(startOfTomorrow)));
        long followUpsOverdue = count("""
                        select count(*) from follow_ups
                        where tenant_id = :tenant and status = 'PENDING' and due_at < :now"""
                        + followUpOwner + followUpInterest,
                with(base, "now", Timestamp.from(now)));

        List<TeamMemberMetric> team = user.isAdmin()
                ? teamMetrics(with(base, "now", Timestamp.from(now)), interestId != null, days != null) : List.of();

        return new DashboardResponse(days, totalLeads, newLeads, openDeals, sumValue(stages, StageType.OPEN), wonDeals,
                sumValue(stages, StageType.WON), lostDeals, conversionRate, followUpsToday, followUpsOverdue, stages,
                team, interestMetrics(base, ownerFilter != null, days != null));
    }

    /**
     * Do maior valor ganho para o menor. A última linha, sem pessoa, junta o que não é de nenhum membro ativo, e só vem
     * quando tem algo.
     */
    private List<TeamMemberMetric> teamMetrics(Map<String, Object> params, boolean byInterest, boolean inPeriod) {
        String lead = (byInterest ? " and l.interest_id = :interest" : "")
                + (inPeriod ? " and l.created_at >= :since" : "");
        String won = "s.type = 'WON'" + (inPeriod ? " and " + CLOSED_IN_PERIOD : "");
        String deal = byInterest
                ? " and exists (select 1 from leads li where li.id = d.lead_id and li.interest_id = :interest)" : "";
        String followUp = byInterest
                ? " and exists (select 1 from leads li where li.id = f.lead_id and li.interest_id = :interest)" : "";
        return jdbc.sql("""
                        with lead_totals as (
                            select l.owner_id as user_id, count(*) as leads
                            from leads l where l.tenant_id = :tenant %1$s
                            group by l.owner_id),
                        deal_totals as (
                            select d.owner_id as user_id, count(*) filter (where s.type = 'OPEN') as open_deals,
                                   count(*) filter (where %2$s) as won_deals, sum(d.value) filter (where %2$s) as won_value
                            from deals d join pipeline_stages s on s.id = d.stage_id
                            where d.tenant_id = :tenant %3$s
                            group by d.owner_id),
                        follow_up_totals as (
                            select f.assignee_id as user_id, count(*) as pending,
                                   count(*) filter (where f.due_at < :now) as overdue
                            from follow_ups f where f.tenant_id = :tenant and f.status = 'PENDING' %4$s
                            group by f.assignee_id),
                        totals as (
                            select user_id, leads, 0 as open_deals, 0 as won_deals, 0 as won_value, 0 as pending,
                                   0 as overdue
                            from lead_totals
                            union all select user_id, 0, open_deals, won_deals, won_value, 0, 0 from deal_totals
                            union all select user_id, 0, 0, 0, 0, pending, overdue from follow_up_totals),
                        members as (
                            select m.user_id, u.name, m.role, m.job_title
                            from memberships m join users u on u.id = m.user_id
                            where m.tenant_id = :tenant and m.active = true)
                        select m.user_id, m.name, m.role, m.job_title,
                               coalesce(sum(t.leads), 0) as leads, coalesce(sum(t.open_deals), 0) as open_deals,
                               coalesce(sum(t.won_deals), 0) as won_deals, coalesce(sum(t.won_value), 0) as won_value,
                               coalesce(sum(t.pending), 0) as pending, coalesce(sum(t.overdue), 0) as overdue
                        from members m full join totals t on t.user_id = m.user_id
                        group by m.user_id, m.name, m.role, m.job_title
                        having m.user_id is not null
                            or sum(t.leads) + sum(t.open_deals) + sum(t.won_deals) + sum(t.pending) > 0
                        order by m.user_id is null, won_value desc, won_deals desc, m.name
                        """.formatted(lead, won, deal, followUp))
                .params(params)
                .query((rs, rowNum) -> new TeamMemberMetric(
                        rs.getObject("user_id", UUID.class),
                        rs.getString("name"),
                        rs.getString("role") == null ? null : Role.valueOf(rs.getString("role")),
                        rs.getString("job_title"),
                        rs.getLong("leads"),
                        rs.getLong("open_deals"),
                        rs.getLong("won_deals"),
                        rs.getBigDecimal("won_value"),
                        rs.getLong("pending"),
                        rs.getLong("overdue")))
                .list();
    }

    /**
     * Leads novos e oportunidades ganhas no período por interesse, na ordem do catálogo. Itens ativos aparecem mesmo zerados
     * (mostra o que ninguém procura); inativos e "Sem interesse" só quando têm dados.
     */
    private List<InterestMetric> interestMetrics(Map<String, Object> params, boolean ownOnly, boolean inPeriod) {
        String leadFilter = (ownOnly ? " and (l.owner_id = :owner or l.owner_id is null)" : "")
                + (inPeriod ? " and l.created_at >= :since" : "");
        String dealFilter = (ownOnly ? " and d.owner_id = :owner" : "")
                + (inPeriod ? " and " + CLOSED_IN_PERIOD : "");

        Map<UUID, Long> leadsByInterest = new HashMap<>();
        jdbc.sql("select l.interest_id, count(*) as total from leads l where l.tenant_id = :tenant" + leadFilter
                        + " group by l.interest_id")
                .params(params)
                .query(rs -> {
                    leadsByInterest.put(rs.getObject("interest_id", UUID.class), rs.getLong("total"));
                });

        Map<UUID, Long> wonCountByInterest = new HashMap<>();
        Map<UUID, BigDecimal> wonValueByInterest = new HashMap<>();
        jdbc.sql("""
                        select l.interest_id, count(*) as total, coalesce(sum(d.value), 0) as amount
                        from deals d
                        join pipeline_stages s on s.id = d.stage_id
                        join leads l on l.id = d.lead_id
                        where d.tenant_id = :tenant and s.type = 'WON' %s
                        group by l.interest_id
                        """.formatted(dealFilter))
                .params(params)
                .query(rs -> {
                    UUID interest = rs.getObject("interest_id", UUID.class);
                    wonCountByInterest.put(interest, rs.getLong("total"));
                    wonValueByInterest.put(interest, rs.getBigDecimal("amount"));
                });

        List<InterestMetric> metrics = new ArrayList<>();
        jdbc.sql("select id, name, active from catalog_items where tenant_id = :tenant order by position, name")
                .params(params)
                .query(rs -> {
                    UUID id = rs.getObject("id", UUID.class);
                    InterestMetric metric = metricFor(id, rs.getString("name"), rs.getBoolean("active"),
                            leadsByInterest, wonCountByInterest, wonValueByInterest);
                    if (metric.active() || metric.leads() > 0 || metric.wonDeals() > 0) {
                        metrics.add(metric);
                    }
                });
        InterestMetric none = metricFor(null, null, true, leadsByInterest, wonCountByInterest, wonValueByInterest);
        if (none.leads() > 0 || none.wonDeals() > 0) {
            metrics.add(none);
        }
        return metrics;
    }

    private static InterestMetric metricFor(UUID id, String name, boolean active, Map<UUID, Long> leads,
                                            Map<UUID, Long> wonCount, Map<UUID, BigDecimal> wonValue) {
        return new InterestMetric(id, name, active, leads.getOrDefault(id, 0L), wonCount.getOrDefault(id, 0L),
                wonValue.getOrDefault(id, BigDecimal.ZERO));
    }

    private long count(String sql, Map<String, Object> params) {
        Long result = jdbc.sql(sql).params(params).query(Long.class).single();
        return result == null ? 0 : result;
    }

    private static Map<String, Object> with(Map<String, Object> base, String key, Object value) {
        Map<String, Object> copy = new HashMap<>(base);
        copy.put(key, value);
        return copy;
    }

    private static long sumCount(List<StageMetric> stages, StageType type) {
        return stages.stream().filter(stage -> stage.type() == type).mapToLong(StageMetric::count).sum();
    }

    private static BigDecimal sumValue(List<StageMetric> stages, StageType type) {
        return stages.stream().filter(stage -> stage.type() == type).map(StageMetric::value)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
