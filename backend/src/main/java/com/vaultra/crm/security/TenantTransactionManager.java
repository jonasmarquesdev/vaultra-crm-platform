package com.vaultra.crm.security;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.hibernate.Session;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.vendor.HibernateJpaDialect;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;

import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

/**
 * {@link JpaTransactionManager} que define a empresa do usuário autenticado logo após o BEGIN de cada transação,
 * para as políticas de Row-Level Security do PostgreSQL (ver {@link TenantScope}).
 * <p>
 * Vale para {@code @Transactional}, {@code TransactionTemplate} e os métodos dos repositórios do Spring Data, e o
 * JdbcClient usado dentro da transação compartilha a mesma conexão. Sem usuário autenticado (login, webhooks,
 * tarefas agendadas) nada é definido.
 */
public class TenantTransactionManager extends JpaTransactionManager {

    @Override
    public void afterPropertiesSet() {
        super.afterPropertiesSet();
        // Substitui o dialeto copiado da EntityManagerFactory, que é um HibernateJpaDialect com a configuração padrão.
        setJpaDialect(new TenantAwareJpaDialect());
    }

    /**
     * O gancho fica no dialeto, e não em {@code doBegin}: se o {@code set_config} falhar, o próprio
     * JpaTransactionManager desfaz a transação e fecha o EntityManager, sem deixar recursos presos à thread.
     */
    static class TenantAwareJpaDialect extends HibernateJpaDialect {

        @Override
        public Object beginTransaction(EntityManager entityManager, TransactionDefinition definition)
                throws PersistenceException, SQLException, TransactionException {
            Object transactionData = super.beginTransaction(entityManager, definition);
            Optional<UUID> tenantId = AuthenticatedUserArgumentResolver.find().map(AuthenticatedUser::tenantId);
            if (tenantId.isPresent()) {
                entityManager.unwrap(Session.class)
                        .doWork(connection -> TenantScope.apply(connection, tenantId.get()));
            }
            return transactionData;
        }
    }
}
