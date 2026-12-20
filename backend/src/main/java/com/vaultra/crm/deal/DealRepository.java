package com.vaultra.crm.deal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    @Override
    @EntityGraph(attributePaths = {"lead", "stage"})
    Page<Deal> findAll(Specification<Deal> spec, Pageable pageable);

    /** Busca pelo título ou pelo nome do lead. {@code ownerId} nulo procura nas oportunidades da empresa toda. */
    default Page<Deal> search(UUID tenantId, UUID ownerId, String term, Pageable pageable) {
        String like = "%" + term.toLowerCase() + "%";
        Specification<Deal> spec = (root, query, cb) -> cb.and(
                cb.equal(root.get("tenantId"), tenantId),
                cb.or(cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("lead").get("name")), like)));
        if (ownerId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("owner").get("id"), ownerId));
        }
        return findAll(spec, pageable);
    }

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
