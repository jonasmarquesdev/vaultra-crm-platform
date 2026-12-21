package com.vaultra.crm.user;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MembershipRepository extends JpaRepository<Membership, UUID> {

    /** Ativo ou não. */
    @EntityGraph(attributePaths = "user")
    Optional<Membership> findByTenantIdAndUserId(UUID tenantId, UUID userId);

    @EntityGraph(attributePaths = "user")
    Optional<Membership> findByTenantIdAndUserIdAndActiveTrue(UUID tenantId, UUID userId);

    @Query("""
            select m from Membership m join fetch m.user u
            where m.tenantId = :tenantId and m.active = true and lower(u.email) = lower(:email)
            """)
    Optional<Membership> findActiveByEmail(UUID tenantId, String email);

    @EntityGraph(attributePaths = "user")
    List<Membership> findAllByTenantIdOrderByUserNameAsc(UUID tenantId);

    List<Membership> findAllByTenantIdAndRoleAndActiveTrue(UUID tenantId, Role role);

    boolean existsByTenantIdAndUserId(UUID tenantId, UUID userId);

    boolean existsByTenantIdAndUserIdAndActiveTrue(UUID tenantId, UUID userId);

    long countByTenantIdAndActiveTrue(UUID tenantId);

    /** Quem pode ser responsável por um registro da empresa. */
    default Optional<User> findActiveUser(UUID tenantId, UUID userId) {
        return findByTenantIdAndUserIdAndActiveTrue(tenantId, userId).map(Membership::getUser);
    }
}
