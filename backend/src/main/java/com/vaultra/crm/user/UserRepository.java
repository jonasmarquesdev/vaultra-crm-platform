package com.vaultra.crm.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    /** Só encontra usuários da empresa da transação (RLS). Para saber se o e-mail existe na plataforma, use o TenantLookup. */
    @Query("select u from User u where lower(u.email) = lower(:email)")
    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByIdAndTenantId(UUID id, UUID tenantId);

    List<User> findAllByTenantIdOrderByNameAsc(UUID tenantId);

    List<User> findAllByTenantIdAndRoleAndActiveTrue(UUID tenantId, Role role);

    long countByTenantIdAndActiveTrue(UUID tenantId);
}
