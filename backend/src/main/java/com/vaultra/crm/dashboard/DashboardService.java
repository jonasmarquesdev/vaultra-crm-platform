package com.vaultra.crm.dashboard;

import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.dashboard.DashboardDtos.DashboardResponse;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Agregações do dashboard em SQL direto (JdbcClient): são leituras de relatório, sem necessidade de entidades.
 * Toda consulta filtra por {@code tenant_id}; para perfis não-admin também por responsável.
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
    public DashboardResponse summary(AuthenticatedUser user) {
        UUID tenantId = user.tenantId();
        UUID ownerFilter = user.isAdmin() ? null : user.userId();
        ZoneId zone = tenantRepository.findById(tenantId).orElseThrow(() -> new NotFoundException("Empresa")).zoneId();
        Instant now = Instant.now();
        Instant startOfToday = LocalDate.now(zone).atStartOfDay(zone).toInstant();
        Instant startOfTomorrow = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant();

        String leadOwner = ownerFilter == null ? "" : " and (owner_id = :owner or owner_id is null)";
        String dealOwner = ownerFilter == null ? "" : " and d.owner_id = :owner";
        String followUpOwner = ownerFilter == null ? "" : " and assignee_id = :owner";

        Map<String, Object> base = ownerFilter == null
                ? Map.of("tenant", tenantId)
                : Map.of("tenant", tenantId, "owner", ownerFilter);

        long totalLeads = count("select count(*) from leads where tenant_id = :tenant" + leadOwner, base);
        long newLeads = count("select count(*) from leads where tenant_id = :tenant and created_at >= :since" + leadOwner,
                with(base, "since", Timestamp.from(now.minus(Duration.ofDays(30)))));

        List<StageMetric> stages = jdbc.sql("""
                        select s.id, s.name, s.type, s.position, count(d.id) as total, coalesce(sum(d.value), 0) as amount
                        from pipeline_stages s
                        left join deals d on d.stage_id = s.id and d.tenant_id = s.tenant_id %s
                        where s.tenant_id = :tenant
                        group by s.id, s.name, s.type, s.position
                        order by s.position
                        """.formatted(dealOwner))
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
                        where tenant_id = :tenant and status = 'PENDING' and due_at >= :start and due_at < :end""" + followUpOwner,
                with(with(base, "start", Timestamp.from(startOfToday)), "end", Timestamp.from(startOfTomorrow)));
        long followUpsOverdue = count("""
                        select count(*) from follow_ups
                        where tenant_id = :tenant and status = 'PENDING' and due_at < :now""" + followUpOwner,
                with(base, "now", Timestamp.from(now)));

        List<TeamMemberMetric> team = user.isAdmin() ? teamMetrics(tenantId, now) : List.of();

        return new DashboardResponse(totalLeads, newLeads, openDeals, sumValue(stages, StageType.OPEN), wonDeals,
                sumValue(stages, StageType.WON), lostDeals, conversionRate, followUpsToday, followUpsOverdue, stages,
                team);
    }

    private List<TeamMemberMetric> teamMetrics(UUID tenantId, Instant now) {
        return jdbc.sql("""
                        select u.id, u.name, u.role,
                          (select count(*) from leads l where l.tenant_id = u.tenant_id and l.owner_id = u.id) as leads,
                          (select count(*) from deals d join pipeline_stages s on s.id = d.stage_id
                             where d.tenant_id = u.tenant_id and d.owner_id = u.id and s.type = 'OPEN') as open_deals,
                          (select count(*) from deals d join pipeline_stages s on s.id = d.stage_id
                             where d.tenant_id = u.tenant_id and d.owner_id = u.id and s.type = 'WON') as won_deals,
                          (select coalesce(sum(d.value), 0) from deals d join pipeline_stages s on s.id = d.stage_id
                             where d.tenant_id = u.tenant_id and d.owner_id = u.id and s.type = 'WON') as won_value,
                          (select count(*) from follow_ups f
                             where f.tenant_id = u.tenant_id and f.assignee_id = u.id and f.status = 'PENDING') as pending_follow_ups,
                          (select count(*) from follow_ups f
                             where f.tenant_id = u.tenant_id and f.assignee_id = u.id and f.status = 'PENDING'
                               and f.due_at < :now) as overdue_follow_ups
                        from users u
                        where u.tenant_id = :tenant and u.active = true
                        order by u.name
                        """)
                .param("tenant", tenantId)
                .param("now", Timestamp.from(now))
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
