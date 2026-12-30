package com.vaultra.crm.lead;

import com.vaultra.crm.common.PhoneNumbers;
import com.vaultra.crm.security.AuthenticatedUser;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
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

    /**
     * Ordena pelo último contato. Quem nunca teve contato entra pela data de cadastro, como em Clientes: conta há quanto
     * tempo a pessoa espera.
     */
    static Specification<Lead> orderedByLastContact(boolean ascending) {
        return (root, query, cb) -> {
            Expression<Instant> lastContact = cb.function("app_lead_last_contact", Instant.class,
                    root.get("tenantId"), root.get("id"));
            Expression<Instant> since = cb.coalesce(lastContact, root.get("createdAt"));
            query.orderBy(ascending ? cb.asc(since) : cb.desc(since), cb.asc(root.get("id")));
            return null;
        };
    }

    /**
     * Busca por nome, e-mail ou telefone (só quando o termo é um telefone, com ou sem formatação).
     *
     * @param byInterest também procura no nome do interesse.
     */
    static Specification<Lead> matches(String search, boolean byInterest) {
        if (search == null || search.isBlank()) {
            return null;
        }
        String like = "%" + search.trim().toLowerCase() + "%";
        String digits = PhoneNumbers.searchDigits(search);
        return (root, query, cb) -> {
            List<Predicate> fields = new ArrayList<>();
            fields.add(cb.like(cb.lower(root.get("name")), like));
            fields.add(cb.like(cb.lower(root.get("email")), like));
            if (digits != null) {
                fields.add(cb.like(root.get("phone"), "%" + digits + "%"));
            }
            if (byInterest) {
                // Junção à esquerda: sem ela, os leads sem interesse sairiam do resultado.
                fields.add(cb.like(cb.lower(root.join("interest", JoinType.LEFT).get("name")), like));
            }
            return cb.or(fields.toArray(Predicate[]::new));
        };
    }
}
