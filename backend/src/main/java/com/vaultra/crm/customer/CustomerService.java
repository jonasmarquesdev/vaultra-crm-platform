package com.vaultra.crm.customer;

import com.vaultra.crm.catalog.CatalogDtos.CatalogRef;
import com.vaultra.crm.common.web.PageResponse;
import com.vaultra.crm.common.web.UserRef;
import com.vaultra.crm.customer.CustomerDtos.CustomerSort;
import com.vaultra.crm.customer.CustomerDtos.CustomerSummary;
import com.vaultra.crm.customer.CustomerDtos.NextTask;
import com.vaultra.crm.customer.CustomerDtos.RetentionSummary;
import com.vaultra.crm.customer.CustomerDtos.UpcomingTask;
import com.vaultra.crm.followup.FollowUpKind;
import com.vaultra.crm.lead.ClientType;
import com.vaultra.crm.lead.LeadDtos.LeadRef;
import com.vaultra.crm.security.AuthenticatedUser;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Pós-venda: clientes são leads com oportunidade em etapa "Fechado Ganho" (ou marcados com status CUSTOMER).
 * Leituras de relatório em SQL direto, como no dashboard. Toda consulta filtra por {@code tenant_id}; perfis
 * não-admin veem os próprios clientes e os sem responsável, e só as próprias tarefas.
 */
@Service
public class CustomerService {

    public static final int MAX_PAGE_SIZE = 100;
    private static final int UPCOMING_LIMIT = 10;

    /** Base de todas as consultas. O último contato considera interações, mensagens do WhatsApp e o fechamento. */
    private static final String CUSTOMERS = """
            with customers as (
                select l.id, l.name, l.phone, l.email, l.client_type, l.estimated_value, l.created_at,
                       l.owner_id, ow.name as owner_name,
                       l.interest_id, ci.name as interest_name, ci.active as interest_active,
                       won.customer_since, coalesce(won.won_value, 0) as won_value,
                       greatest(ia.last_interaction, cv.last_message, won.customer_since) as last_contact_at
                from leads l
                left join users ow on ow.id = l.owner_id
                left join catalog_items ci on ci.id = l.interest_id
                left join lateral (
                    select min(coalesce(d.closed_at, d.updated_at)) as customer_since, sum(d.value) as won_value,
                           count(*) as won_deals
                    from deals d
                    join pipeline_stages s on s.id = d.stage_id
                    where d.lead_id = l.id and s.type = 'WON') won on true
                left join lateral (
                    select max(i.occurred_at) as last_interaction from interactions i where i.lead_id = l.id) ia on true
                left join lateral (
                    select max(c.last_message_at) as last_message from conversations c where c.lead_id = l.id) cv on true
                where l.tenant_id = :tenant
                  and (l.status = 'CUSTOMER' or won.won_deals > 0)
                  %s
            )
            """;

    private final JdbcClient jdbc;

    public CustomerService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public PageResponse<CustomerSummary> list(AuthenticatedUser user, String search, UUID interestId,
                                              Integer inactiveDays, CustomerSort sort, int page, int size) {
        Instant now = Instant.now();
        int pageSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int pageIndex = Math.max(page, 0);
        Query query = baseQuery(user, now);
        query.searchAndInterest(search, interestId);
        String inactive = "";
        if (inactiveDays != null) {
            inactive = "where coalesce(c.last_contact_at, c.created_at) < :cutoff";
            query.params.put("cutoff", Timestamp.from(now.minus(Duration.ofDays(inactiveDays))));
        }
        String cte = CUSTOMERS.formatted(query.where());

        Long total = jdbc.sql(cte + "select count(*) from customers c " + inactive)
                .params(query.params)
                .query(Long.class)
                .single();

        Map<String, Object> params = new HashMap<>(query.params);
        params.put("limit", pageSize);
        params.put("offset", pageIndex * pageSize);
        List<CustomerSummary> content = jdbc.sql(cte + """
                        select c.*, nt.id as task_id, nt.title as task_title, nt.kind as task_kind, nt.due_at as task_due_at,
                               coalesce(tc.pending, 0) as pending_tasks, coalesce(tc.overdue, 0) as overdue_tasks
                        from customers c
                        left join lateral (
                            select f.id, f.title, f.kind, f.due_at from follow_ups f
                            where f.lead_id = c.id and f.status = 'PENDING' %1$s
                            order by f.due_at
                            limit 1) nt on true
                        left join lateral (
                            select count(*) as pending, count(*) filter (where f.due_at < :now) as overdue
                            from follow_ups f
                            where f.lead_id = c.id and f.status = 'PENDING' %1$s) tc on true
                        %2$s
                        order by %3$s
                        limit :limit offset :offset
                        """.formatted(query.assigneeFilter("f"), inactive, orderBy(sort)))
                .params(params)
                .query((rs, rowNum) -> toSummary(rs, now))
                .list();

        long totalElements = total == null ? 0 : total;
        int totalPages = (int) Math.ceil((double) totalElements / pageSize);
        return new PageResponse<>(content, pageIndex, pageSize, totalElements, totalPages);
    }

    @Transactional(readOnly = true)
    public RetentionSummary summary(AuthenticatedUser user, int inactiveDays, int dueSoonDays) {
        Instant now = Instant.now();
        Query query = baseQuery(user, now);
        query.params.put("cutoff", Timestamp.from(now.minus(Duration.ofDays(inactiveDays))));
        query.params.put("soon", Timestamp.from(now.plus(Duration.ofDays(dueSoonDays))));
        String cte = CUSTOMERS.formatted(query.where());

        long[] customers = jdbc.sql(cte + """
                        select count(*) as total,
                               count(*) filter (where coalesce(c.last_contact_at, c.created_at) < :cutoff) as inactive
                        from customers c
                        """)
                .params(query.params)
                .query((rs, rowNum) -> new long[]{rs.getLong("total"), rs.getLong("inactive")})
                .single();

        long[] tasks = jdbc.sql(cte + """
                        select count(*) filter (where f.due_at < :now) as overdue,
                               count(*) filter (where f.due_at >= :now and f.due_at < :soon) as due_soon
                        from follow_ups f
                        join customers c on c.id = f.lead_id
                        where f.tenant_id = :tenant and f.status = 'PENDING' %s
                        """.formatted(query.assigneeFilter("f")))
                .params(query.params)
                .query((rs, rowNum) -> new long[]{rs.getLong("overdue"), rs.getLong("due_soon")})
                .single();

        Map<String, Object> params = new HashMap<>(query.params);
        params.put("limit", UPCOMING_LIMIT);
        List<UpcomingTask> upcoming = jdbc.sql(cte + """
                        select f.id, f.title, f.kind, f.due_at, c.id as lead_id, c.name as lead_name,
                               u.id as assignee_id, u.name as assignee_name
                        from follow_ups f
                        join customers c on c.id = f.lead_id
                        join users u on u.id = f.assignee_id
                        where f.tenant_id = :tenant and f.status = 'PENDING' and f.due_at < :soon %s
                        order by f.due_at
                        limit :limit
                        """.formatted(query.assigneeFilter("f")))
                .params(params)
                .query((rs, rowNum) -> {
                    Instant dueAt = rs.getTimestamp("due_at").toInstant();
                    return new UpcomingTask(
                            rs.getObject("id", UUID.class),
                            rs.getString("title"),
                            FollowUpKind.valueOf(rs.getString("kind")),
                            dueAt,
                            dueAt.isBefore(now),
                            new LeadRef(rs.getObject("lead_id", UUID.class), rs.getString("lead_name")),
                            new UserRef(rs.getObject("assignee_id", UUID.class), rs.getString("assignee_name")));
                })
                .list();

        return new RetentionSummary(customers[0], customers[1], inactiveDays, tasks[0], tasks[1], dueSoonDays, upcoming);
    }

    private static Query baseQuery(AuthenticatedUser user, Instant now) {
        Query query = new Query(user);
        query.params.put("tenant", user.tenantId());
        query.params.put("now", Timestamp.from(now));
        if (!user.isAdmin()) {
            query.params.put("me", user.userId());
            query.conditions.append(" and (l.owner_id = :me or l.owner_id is null)");
        }
        return query;
    }

    private static String orderBy(CustomerSort sort) {
        return switch (sort == null ? CustomerSort.LAST_CONTACT : sort) {
            case LAST_CONTACT -> "coalesce(c.last_contact_at, c.created_at) asc, lower(c.name)";
            case NAME -> "lower(c.name), c.id";
            case CUSTOMER_SINCE -> "c.customer_since desc nulls last, lower(c.name)";
            case NEXT_TASK -> "nt.due_at asc nulls last, lower(c.name)";
        };
    }

    private static CustomerSummary toSummary(ResultSet rs, Instant now) throws SQLException {
        UUID ownerId = rs.getObject("owner_id", UUID.class);
        UUID interestId = rs.getObject("interest_id", UUID.class);
        UUID taskId = rs.getObject("task_id", UUID.class);
        Instant lastContact = instant(rs, "last_contact_at");
        Instant reference = lastContact != null ? lastContact : instant(rs, "created_at");
        String clientType = rs.getString("client_type");

        NextTask nextTask = null;
        if (taskId != null) {
            Instant dueAt = instant(rs, "task_due_at");
            nextTask = new NextTask(taskId, rs.getString("task_title"), FollowUpKind.valueOf(rs.getString("task_kind")),
                    dueAt, dueAt.isBefore(now));
        }
        return new CustomerSummary(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                rs.getString("phone"),
                rs.getString("email"),
                interestId == null ? null : new CatalogRef(interestId, rs.getString("interest_name"),
                        rs.getBoolean("interest_active")),
                ownerId == null ? null : new UserRef(ownerId, rs.getString("owner_name")),
                clientType == null ? null : ClientType.valueOf(clientType),
                rs.getBigDecimal("estimated_value"),
                instant(rs, "customer_since"),
                rs.getBigDecimal("won_value"),
                lastContact,
                Math.max(0, Duration.between(reference, now).toDays()),
                nextTask,
                rs.getLong("pending_tasks"),
                rs.getLong("overdue_tasks"));
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }

    /** Filtros montados com parâmetros nomeados (nada do usuário é concatenado no SQL). */
    private static final class Query {

        private final AuthenticatedUser user;
        private final StringBuilder conditions = new StringBuilder();
        private final Map<String, Object> params = new HashMap<>();

        private Query(AuthenticatedUser user) {
            this.user = user;
        }

        void searchAndInterest(String search, UUID interestId) {
            if (search != null && !search.isBlank()) {
                params.put("search", "%" + search.trim().toLowerCase() + "%");
                String digits = search.replaceAll("\\D", "");
                if (digits.isEmpty()) {
                    conditions.append(" and (lower(l.name) like :search or lower(coalesce(l.email, '')) like :search)");
                } else {
                    params.put("digits", "%" + digits + "%");
                    conditions.append(" and (lower(l.name) like :search or lower(coalesce(l.email, '')) like :search"
                            + " or l.phone like :digits)");
                }
            }
            if (interestId != null) {
                params.put("interest", interestId);
                conditions.append(" and l.interest_id = :interest");
            }
        }

        String where() {
            return conditions.toString();
        }

        /** Não-admin vê só as próprias tarefas, como na tela de follow-ups. */
        String assigneeFilter(String alias) {
            return user.isAdmin() ? "" : " and " + alias + ".assignee_id = :me";
        }
    }
}
