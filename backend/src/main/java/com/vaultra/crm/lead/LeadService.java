package com.vaultra.crm.lead;

import com.vaultra.crm.common.PhoneNumbers;
import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.common.web.PageResponse;
import com.vaultra.crm.lead.LeadDtos.LeadRequest;
import com.vaultra.crm.lead.LeadDtos.LeadResponse;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.user.User;
import com.vaultra.crm.user.UserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class LeadService {

    private final LeadRepository leadRepository;
    private final UserRepository userRepository;

    public LeadService(LeadRepository leadRepository, UserRepository userRepository) {
        this.leadRepository = leadRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<LeadResponse> search(AuthenticatedUser user, String search, LeadStatus status,
                                             LeadSource source, UUID ownerId, Pageable pageable) {
        Specification<Lead> spec = Specification.allOf(
                LeadSpecifications.visibleTo(user),
                LeadSpecifications.matches(search),
                LeadSpecifications.hasStatus(status),
                LeadSpecifications.hasSource(source),
                LeadSpecifications.ownedBy(ownerId));
        return PageResponse.of(leadRepository.findAll(spec, pageable), LeadResponse::of);
    }

    @Transactional(readOnly = true)
    public LeadResponse get(AuthenticatedUser user, UUID leadId) {
        return LeadResponse.of(loadAccessible(user, leadId));
    }

    @Transactional
    public LeadResponse create(AuthenticatedUser user, LeadRequest request) {
        Lead lead = new Lead(user.tenantId(), request.name().trim(), request.source());
        apply(user, lead, request);
        if (request.ownerId() == null) {
            // Cadastro manual: o responsável padrão é quem criou (leads sem responsável vêm do WhatsApp).
            lead.setOwner(resolveOwner(user, user.userId()));
        }
        return LeadResponse.of(leadRepository.save(lead));
    }

    @Transactional
    public LeadResponse update(AuthenticatedUser user, UUID leadId, LeadRequest request) {
        Lead lead = loadAccessible(user, leadId);
        lead.setName(request.name().trim());
        lead.setSource(request.source());
        apply(user, lead, request);
        return LeadResponse.of(lead);
    }

    @Transactional
    public void delete(AuthenticatedUser user, UUID leadId) {
        leadRepository.delete(loadAccessible(user, leadId));
    }

    /**
     * Carrega um lead garantindo empresa e visibilidade. Usado também pelos módulos de oportunidades,
     * follow-ups e conversas para validar vínculos.
     */
    @Transactional(readOnly = true)
    public Lead loadAccessible(AuthenticatedUser user, UUID leadId) {
        Lead lead = leadRepository.findByIdAndTenantId(leadId, user.tenantId())
                .orElseThrow(() -> new NotFoundException("Lead"));
        if (!user.isAdmin() && lead.getOwner() != null && !lead.getOwner().getId().equals(user.userId())) {
            throw new NotFoundException("Lead");
        }
        return lead;
    }

    private void apply(AuthenticatedUser user, Lead lead, LeadRequest request) {
        lead.setPhone(PhoneNumbers.normalize(request.phone()));
        lead.setEmail(blankToNull(request.email()));
        lead.setNotes(blankToNull(request.notes()));
        if (request.status() != null) {
            lead.setStatus(request.status());
        }
        if (request.ownerId() != null) {
            lead.setOwner(resolveOwner(user, request.ownerId()));
        }
    }

    private User resolveOwner(AuthenticatedUser user, UUID ownerId) {
        if (!user.isAdmin() && !ownerId.equals(user.userId())) {
            throw new BusinessException("FORBIDDEN_ASSIGNMENT",
                    "Apenas o administrador pode atribuir leads a outros usuários", HttpStatus.FORBIDDEN);
        }
        return userRepository.findByIdAndTenantId(ownerId, user.tenantId())
                .filter(User::isActive)
                .orElseThrow(() -> new NotFoundException("Responsável"));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
