package com.vaultra.crm.followup;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FollowUpRepository extends JpaRepository<FollowUp, UUID>, JpaSpecificationExecutor<FollowUp> {

    @EntityGraph(attributePaths = {"assignee", "lead", "deal"})
    Optional<FollowUp> findByIdAndTenantId(UUID id, UUID tenantId);

    @Override
    @EntityGraph(attributePaths = {"assignee", "lead", "deal"})
    List<FollowUp> findAll(Specification<FollowUp> spec, Sort sort);

    /** Já existe a próxima ocorrência gerada a partir desta tarefa? */
    boolean existsByPreviousId(UUID previousId);
}
