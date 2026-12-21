package com.vaultra.crm.dashboard;

import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.dashboard.DashboardDtos.DashboardResponse;
import com.vaultra.crm.dashboard.DashboardDtos.InterestMetric;
import com.vaultra.crm.dashboard.DashboardDtos.StageMetric;
import com.vaultra.crm.dashboard.DashboardDtos.TeamMemberMetric;
import com.vaultra.crm.pipeline.StageType;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.tenant.TenantRepository;
import com.vaultra.crm.user.Role;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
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
 */
@Service
public class DashboardService {

    private final JdbcClient jdbc;
    private final TenantRepository tenantRepository;

    public DashboardService(JdbcClient jdbc, TenantRepository tenantRepository) {
        this.jdbc = jdbc;
        this.tenantRepository = tenantRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResponse summary(AuthenticatedUser user, UUID interestId) {
        UUID tenantId = user.tenantId();
        UUID ownerFilter = user.isAdmin() ? null : user.userId();
        ZoneId zone = tenantRepository.findById(tenantId).orElseThrow(() -> new NotFoundException("Empresa")).zoneId();
        Instant now = Instant.now();
        Instant startOfToday = LocalDate.now(zone).atStartOfDay(zone).toInstant();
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

        long totalLeads = count("select count(*) from leads where tenant_id = :tenant" + leadOwner + leadInterest, base);
        long newLeads = count("select count(*) from leads where tenant_id = :tenant and created_at >= :since"
                        + leadOwner + leadInterest,
                with(base, "since", Timestamp.from(now.minus(Duration.ofDays(30)))));

        List<StageMetric> stages = jdbc.sql("""
                        select s.id, s.name, s.type, s.position, count(d.id) as total, coalesce(sum(d.value), 0) as amount
                        from pipeline_stages s
                        left join deals d on d.stage_id = s.id and d.tenant_id = s.tenant_id %s
                        where s.tenant_id = :tenant
                        group by s.id, s.name, s.type, s.position
                        order by s.position
                        """.formatted(dealOwner + dealInterest))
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

        List<TeamMemberMetric> team = user.isAdmin() ? teamMetrics(tenantId, interestId, now) : List.of();

        return new DashboardResponse(totalLeads, newLeads, openDeals, sumValue(stages, StageType.OPEN), wonDeals,
                sumValue(stages, StageType.WON), lostDeals, conversionRate, followUpsToday, followUpsOverdue, stages,
                team, interestMetrics(tenantId, ownerFilter));
    }

    private List<TeamMemberMetric> teamMetrics(UUID tenantId, UUID interestId, Instant now) {
        String lead = interestId == null ? "" : " and l.interest_id = :interest";
        String deal = interestId == null ? ""
                : " and exists (select 1 from leads li where li.id = d.lead_id and li.interest_id = :interest)";
        String followUp = interestId == null ? ""
                : " and exists (select 1 from leads li where li.id = f.lead_id and li.interest_id = :interest)";
        Map<String, Object> params = new HashMap<>();
        params.put("tenant", tenantId);
        params.put("now", Timestamp.from(now));
        if (interestId != null) {
            params.put("interest", interestId);
        }
        return jdbc.sql("""
                        select u.id, u.name, m.role,
                          (select count(*) from leads l where l.tenant_id = m.tenant_id and l.owner_id = u.id %1$s) as leads,
                          (select count(*) from deals d join pipeline_stages s on s.id = d.stage_id
                             where d.tenant_id = m.tenant_id and d.owner_id = u.id and s.type = 'OPEN' %2$s) as open_deals,
                          (select count(*) from deals d join pipeline_stages s on s.id = d.stage_id
                             where d.tenant_id = m.tenant_id and d.owner_id = u.id and s.type = 'WON' %2$s) as won_deals,
                          (select coalesce(sum(d.value), 0) from deals d join pipeline_stages s on s.id = d.stage_id
                             where d.tenant_id = m.tenant_id and d.owner_id = u.id and s.type = 'WON' %2$s) as won_value,
                          (select count(*) from follow_ups f
                             where f.tenant_id = m.tenant_id and f.assignee_id = u.id and f.status = 'PENDING' %3$s)
                             as pending_follow_ups,
                          (select count(*) from follow_ups f
                             where f.tenant_id = m.tenant_id and f.assignee_id = u.id and f.status = 'PENDING'
                               and f.due_at < :now %3$s) as overdue_follow_ups
                        from memberships m
                        join users u on u.id = m.user_id
                        where m.tenant_id = :tenant and m.active = true
                        order by u.name
                        """.formatted(lead, deal, followUp))
                .params(params)
                .query((rs, rowNum) -> new TeamMemberMetric(
                        rs.getObject("id", UUID.class),
                        rs.getString("name"),
                        Role.valueOf(rs.getString("role")),
                        rs.getLong("leads"),
                        rs.getLong("open_deals"),
                        rs.getLong("won_deals"),
                        rs.getBigDecimal("won_value"),
                        rs.getLong("pending_follow_ups"),
                        rs.getLong("overdue_follow_ups")))
                .list();
    }

    /**
     * Leads e oportunidades ganhas por interesse, na ordem do catálogo. Itens ativos aparecem mesmo zerados
     * (mostra o que ninguém procura); inativos e "Sem interesse" só quando têm dados.
     */
    private List<InterestMetric> interestMetrics(UUID tenantId, UUID ownerFilter) {
        Map<String, Object> params = new HashMap<>();
        params.put("tenant", tenantId);
        if (ownerFilter != null) {
            params.put("owner", ownerFilter);
        }
        String leadOwner = ownerFilter == null ? "" : " and (l.owner_id = :owner or l.owner_id is null)";
        String dealOwner = ownerFilter == null ? "" : " and d.owner_id = :owner";

        Map<UUID, Long> leadsByInterest = new HashMap<>();
        jdbc.sql("select l.interest_id, count(*) as total from leads l where l.tenant_id = :tenant" + leadOwner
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
                        """.formatted(dealOwner))
                .params(params)
                .query(rs -> {
                    UUID interest = rs.getObject("interest_id", UUID.class);
                    wonCountByInterest.put(interest, rs.getLong("total"));
                    wonValueByInterest.put(interest, rs.getBigDecimal("amount"));
                });

        List<InterestMetric> metrics = new ArrayList<>();
        jdbc.sql("select id, name, active from catalog_items where tenant_id = :tenant order by position, name")
                .param("tenant", tenantId)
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
