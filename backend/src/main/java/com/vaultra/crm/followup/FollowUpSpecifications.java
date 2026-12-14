package com.vaultra.crm.followup;

import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.UUID;

final class FollowUpSpecifications {

    private FollowUpSpecifications() {
    }

    static Specification<FollowUp> ofTenant(UUID tenantId) {
        return (root, query, cb) -> cb.equal(root.get("tenantId"), tenantId);
    }

    static Specification<FollowUp> assignedTo(UUID assigneeId) {
        return assigneeId == null ? null : (root, query, cb) -> cb.equal(root.get("assignee").get("id"), assigneeId);
    }

    static Specification<FollowUp> hasStatus(FollowUpStatus status) {
        return status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    static Specification<FollowUp> dueFrom(Instant from) {
        return from == null ? null : (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("dueAt"), from);
    }

    static Specification<FollowUp> dueBefore(Instant before) {
        return before == null ? null : (root, query, cb) -> cb.lessThan(root.get("dueAt"), before);
    }

    static Specification<FollowUp> ofLead(UUID leadId) {
        return leadId == null ? null : (root, query, cb) -> cb.equal(root.get("lead").get("id"), leadId);
    }
}
