package com.vaultra.crm.lead;

import com.vaultra.crm.common.PhoneNumbers;
import com.vaultra.crm.security.AuthenticatedUser;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.UUID;

final class LeadSpecifications {

    private LeadSpecifications() {
    }

    /** Isolamento por empresa + visibilidade por perfil (não-admin vê os próprios leads e os sem responsável). */
    static Specification<Lead> visibleTo(AuthenticatedUser user) {
        Specification<Lead> tenant = (root, query, cb) -> cb.equal(root.get("tenantId"), user.tenantId());
        if (user.isAdmin()) {
            return tenant;
        }
        return tenant.and((root, query, cb) -> cb.or(
                cb.isNull(root.get("owner")),
                cb.equal(root.get("owner").get("id"), user.userId())));
    }

    static Specification<Lead> hasStatus(LeadStatus status) {
        return status == null ? null : (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    static Specification<Lead> hasSource(LeadSource source) {
        return source == null ? null : (root, query, cb) -> cb.equal(root.get("source"), source);
    }

    static Specification<Lead> hasInterest(UUID interestId) {
        return interestId == null ? null : (root, query, cb) -> cb.equal(root.get("interest").get("id"), interestId);
    }

    static Specification<Lead> createdSince(Instant instant) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), instant);
    }

    static Specification<Lead> ownedBy(UUID ownerId) {
        return ownerId == null ? null : (root, query, cb) -> cb.equal(root.get("owner").get("id"), ownerId);
    }

    /** Busca por nome, e-mail ou telefone (só quando o termo é um telefone, com ou sem formatação). */
    static Specification<Lead> matches(String search) {
        if (search == null || search.isBlank()) {
            return null;
        }
        String like = "%" + search.trim().toLowerCase() + "%";
        String digits = PhoneNumbers.searchDigits(search);
        return (root, query, cb) -> {
            var byName = cb.like(cb.lower(root.get("name")), like);
            var byEmail = cb.like(cb.lower(root.get("email")), like);
            if (digits == null) {
                return cb.or(byName, byEmail);
            }
            return cb.or(byName, byEmail, cb.like(root.get("phone"), "%" + digits + "%"));
        };
    }
}
