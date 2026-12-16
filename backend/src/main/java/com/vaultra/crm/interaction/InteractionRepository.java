package com.vaultra.crm.interaction;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InteractionRepository extends JpaRepository<Interaction, UUID> {

    @EntityGraph(attributePaths = {"lead", "author"})
    Optional<Interaction> findByIdAndTenantId(UUID id, UUID tenantId);

    @EntityGraph(attributePaths = "author")
    List<Interaction> findByTenantIdAndLeadIdOrderByOccurredAtDesc(UUID tenantId, UUID leadId, Pageable pageable);
}
