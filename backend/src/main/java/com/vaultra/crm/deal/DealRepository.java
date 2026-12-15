package com.vaultra.crm.deal;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DealRepository extends JpaRepository<Deal, UUID>, JpaSpecificationExecutor<Deal> {

    @EntityGraph(attributePaths = {"lead", "lead.interest", "stage", "owner"})
    Optional<Deal> findByIdAndTenantId(UUID id, UUID tenantId);

    @Override
    @EntityGraph(attributePaths = {"lead", "lead.interest", "stage", "owner"})
    List<Deal> findAll(Specification<Deal> spec, Sort sort);

    /** Quadro do funil. Filtros nulos são ignorados. */
    default List<Deal> findBoard(UUID tenantId, UUID ownerId, UUID leadId) {
        Specification<Deal> spec = (root, query, cb) -> cb.equal(root.get("tenantId"), tenantId);
        if (ownerId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("owner").get("id"), ownerId));
        }
        if (leadId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("lead").get("id"), leadId));
        }
        return findAll(spec, Sort.by("updatedAt").descending());
    }
}
