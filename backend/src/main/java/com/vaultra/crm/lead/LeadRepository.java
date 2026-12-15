package com.vaultra.crm.lead;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface LeadRepository extends JpaRepository<Lead, UUID>, JpaSpecificationExecutor<Lead> {

    @EntityGraph(attributePaths = {"owner", "interest"})
    Optional<Lead> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Lead> findFirstByTenantIdAndPhoneOrderByCreatedAtAsc(UUID tenantId, String phone);

    @Override
    @EntityGraph(attributePaths = {"owner", "interest"})
    Page<Lead> findAll(Specification<Lead> spec, Pageable pageable);
}
