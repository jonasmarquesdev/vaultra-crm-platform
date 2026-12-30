package com.vaultra.crm.lead;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeadRepository extends JpaRepository<Lead, UUID>, JpaSpecificationExecutor<Lead> {

    @EntityGraph(attributePaths = {"owner", "interest"})
    Optional<Lead> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Lead> findFirstByTenantIdAndPhoneOrderByCreatedAtAsc(UUID tenantId, String phone);

    @Override
    @EntityGraph(attributePaths = {"owner", "interest"})
    Page<Lead> findAll(Specification<Lead> spec, Pageable pageable);

    /** Último contato de cada lead. O cálculo, o mesmo de Clientes, está na função do banco (V17). */
    @Query("select l.id as leadId, app_lead_last_contact(l.tenantId, l.id) as at from Lead l where l.id in :leadIds")
    List<LastContact> findLastContacts(Collection<UUID> leadIds);

    interface LastContact {

        UUID getLeadId();

        Instant getAt();
    }
}
