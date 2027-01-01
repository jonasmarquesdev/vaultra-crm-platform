package com.vaultra.crm.tenant;

import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.security.TenantScope;
import com.vaultra.crm.user.Membership;
import com.vaultra.crm.user.MembershipRepository;
import com.vaultra.crm.user.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Exclusão de empresa em duas etapas. Excluir só arquiva: a empresa some para a equipe, e os administradores ainda podem
 * restaurá-la. Passado o prazo ({@link Tenant#RETENTION}), a tarefa diária apaga os dados de vez.
 */
@Service
public class TenantDeletionService {

    private static final Logger log = LoggerFactory.getLogger(TenantDeletionService.class);

    /**
     * Todas as tabelas com {@code tenant_id}, dos registros que apontam para outros até os apontados. A conta das pessoas
     * ({@code users}) fica: elas podem estar em outras empresas ou abrir uma nova. Tabela esquecida aqui faz a exclusão
     * falhar pela chave estrangeira, e o teste TenantDeletionIT confere.
     */
    private static final List<String> TABLES = List.of("notifications", "messages", "conversations", "interactions",
            "follow_ups", "deals", "leads", "catalog_items", "pipeline_stages", "whatsapp_channels", "site_forms",
            "refresh_tokens", "memberships");

    private final TenantRepository tenantRepository;
    private final MembershipRepository membershipRepository;
    private final JdbcClient jdbc;
    private final TenantScope tenantScope;
    private final TransactionTemplate transactionTemplate;

    public TenantDeletionService(TenantRepository tenantRepository, MembershipRepository membershipRepository,
                                 JdbcClient jdbc, TenantScope tenantScope, TransactionTemplate transactionTemplate) {
        this.tenantRepository = tenantRepository;
        this.membershipRepository = membershipRepository;
        this.jdbc = jdbc;
        this.tenantScope = tenantScope;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * @param confirmedName nome da empresa, digitado para confirmar
     * @return quando os dados serão apagados
     */
    @Transactional
    public Instant archive(AuthenticatedUser actor, String confirmedName) {
        Tenant tenant = loadAsAdmin(actor);
        if (!tenant.getName().equalsIgnoreCase(confirmedName.trim())) {
            throw new BusinessException("COMPANY_NAME_MISMATCH", "O nome digitado não é o desta empresa");
        }
        if (tenant.getSubscriptionStatus().grantsAccess()) {
            throw new BusinessException("SUBSCRIPTION_ACTIVE", "Cancele a assinatura antes de excluir a empresa",
                    HttpStatus.CONFLICT);
        }
        if (!tenant.isArchived()) {
            tenant.archive();
            releaseWhatsAppNumber(tenant.getId());
            log.info("Empresa {} excluída por {}; dados apagados a partir de {}", tenant.getId(), actor.userId(),
                    tenant.getPurgeAt());
        }
        return tenant.getPurgeAt();
    }

    /** O número de WhatsApp não volta: ele pode já estar em outra empresa. */
    @Transactional
    public void restore(AuthenticatedUser actor) {
        loadAsAdmin(actor).restore();
    }

    /** O perfil vem do banco: o do access token pode estar até 15 minutos defasado, muito para uma exclusão. */
    private Tenant loadAsAdmin(AuthenticatedUser actor) {
        membershipRepository.findByTenantIdAndUserIdAndActiveTrue(actor.tenantId(), actor.userId())
                .map(Membership::getRole)
                .filter(role -> role == Role.ADMIN_EMPRESA)
                .orElseThrow(() -> new BusinessException("FORBIDDEN",
                        "Apenas o administrador pode excluir ou restaurar a empresa", HttpStatus.FORBIDDEN));
        return tenantRepository.findById(actor.tenantId()).orElseThrow(() -> new NotFoundException("Empresa"));
    }

    /** O número é único na plataforma: arquivada, a empresa não pode impedir outra de usá-lo. As conversas ficam. */
    private void releaseWhatsAppNumber(UUID tenantId) {
        jdbc.sql("update conversations set channel_id = null where tenant_id = :tenant").param("tenant", tenantId)
                .update();
        jdbc.sql("delete from whatsapp_channels where tenant_id = :tenant").param("tenant", tenantId).update();
    }

    /** Apaga diariamente as empresas arquivadas há mais tempo que o prazo. Cada uma na própria transação (RLS). */
    @Scheduled(cron = "0 40 3 * * *")
    public void purgeExpired() {
        Instant archivedUntil = Instant.now().minus(Tenant.RETENTION);
        List<UUID> expired = jdbc.sql("select app_tenants_archived_until(:until)")
                .param("until", Timestamp.from(archivedUntil)).query(UUID.class).list();
        for (UUID tenantId : expired) {
            try {
                transactionTemplate.executeWithoutResult(status -> purge(tenantId, archivedUntil));
            } catch (RuntimeException e) {
                log.error("Falha ao apagar os dados da empresa {}", tenantId, e);
            }
        }
    }

    private void purge(UUID tenantId, Instant archivedUntil) {
        tenantScope.bind(tenantId);
        // Confere de novo, com a linha bloqueada: ela pode ter sido restaurada ou assinada desde a consulta.
        boolean expired = !jdbc.sql("""
                        select id from tenants
                        where id = :tenant and archived_at <= :until and subscription_status in ('INCOMPLETE', 'CANCELED')
                        for update
                        """)
                .param("tenant", tenantId)
                .param("until", Timestamp.from(archivedUntil))
                .query(UUID.class).list().isEmpty();
        if (!expired) {
            return;
        }
        for (String table : TABLES) {
            jdbc.sql("delete from " + table + " where tenant_id = :tenant").param("tenant", tenantId).update();
        }
        jdbc.sql("delete from tenants where id = :tenant").param("tenant", tenantId).update();
        log.info("Dados da empresa {} apagados", tenantId);
    }
}
