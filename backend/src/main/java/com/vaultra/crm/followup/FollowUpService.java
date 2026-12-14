package com.vaultra.crm.followup;

import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.deal.Deal;
import com.vaultra.crm.deal.DealService;
import com.vaultra.crm.followup.FollowUpDtos.FollowUpFilter;
import com.vaultra.crm.followup.FollowUpDtos.FollowUpRequest;
import com.vaultra.crm.followup.FollowUpDtos.FollowUpResponse;
import com.vaultra.crm.lead.LeadService;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.tenant.TenantRepository;
import com.vaultra.crm.user.User;
import com.vaultra.crm.user.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static com.vaultra.crm.followup.FollowUpSpecifications.assignedTo;
import static com.vaultra.crm.followup.FollowUpSpecifications.dueBefore;
import static com.vaultra.crm.followup.FollowUpSpecifications.dueFrom;
import static com.vaultra.crm.followup.FollowUpSpecifications.hasStatus;
import static com.vaultra.crm.followup.FollowUpSpecifications.ofLead;
import static com.vaultra.crm.followup.FollowUpSpecifications.ofTenant;

@Service
public class FollowUpService {

    private final FollowUpRepository followUpRepository;
    private final LeadService leadService;
    private final DealService dealService;
    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;

    public FollowUpService(FollowUpRepository followUpRepository, LeadService leadService, DealService dealService,
                           UserRepository userRepository, TenantRepository tenantRepository) {
        this.followUpRepository = followUpRepository;
        this.leadService = leadService;
        this.dealService = dealService;
        this.userRepository = userRepository;
        this.tenantRepository = tenantRepository;
    }

    @Transactional(readOnly = true)
    public List<FollowUpResponse> list(AuthenticatedUser user, FollowUpFilter filter, UUID assigneeId, UUID leadId) {
        UUID effectiveAssignee = user.isAdmin() ? assigneeId : user.userId();
        Instant now = Instant.now();
        ZoneId zone = tenantZone(user.tenantId());
        Instant startOfToday = LocalDate.now(zone).atStartOfDay(zone).toInstant();
        Instant startOfTomorrow = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant();

        Specification<FollowUp> byFilter = switch (filter) {
            case TODAY -> Specification.allOf(hasStatus(FollowUpStatus.PENDING), dueFrom(startOfToday),
                    dueBefore(startOfTomorrow));
            case OVERDUE -> Specification.allOf(hasStatus(FollowUpStatus.PENDING), dueBefore(now));
            case UPCOMING -> Specification.allOf(hasStatus(FollowUpStatus.PENDING), dueFrom(now));
            case PENDING -> hasStatus(FollowUpStatus.PENDING);
            case DONE -> hasStatus(FollowUpStatus.DONE);
            case ALL -> null;
        };
        Specification<FollowUp> spec = Specification.allOf(
                ofTenant(user.tenantId()), assignedTo(effectiveAssignee), ofLead(leadId), byFilter);
        Sort sort = filter == FollowUpFilter.DONE ? Sort.by("completedAt").descending() : Sort.by("dueAt").ascending();

        return followUpRepository.findAll(spec, sort).stream()
                .map(followUp -> FollowUpResponse.of(followUp, now))
                .toList();
    }

    @Transactional
    public FollowUpResponse create(AuthenticatedUser user, FollowUpRequest request) {
        User assignee = resolveAssignee(user, request.assigneeId() == null ? user.userId() : request.assigneeId());
        FollowUp followUp = new FollowUp(user.tenantId(), request.title().trim(), request.dueAt(), assignee);
        applyLinks(user, followUp, request);
        followUp.setDescription(blankToNull(request.description()));
        return FollowUpResponse.of(followUpRepository.save(followUp), Instant.now());
    }

    @Transactional
    public FollowUpResponse update(AuthenticatedUser user, UUID id, FollowUpRequest request) {
        FollowUp followUp = loadAccessible(user, id);
        followUp.setTitle(request.title().trim());
        followUp.setDescription(blankToNull(request.description()));
        followUp.setDueAt(request.dueAt());
        if (request.assigneeId() != null) {
            followUp.setAssignee(resolveAssignee(user, request.assigneeId()));
        }
        applyLinks(user, followUp, request);
        return FollowUpResponse.of(followUp, Instant.now());
    }

    @Transactional
    public FollowUpResponse complete(AuthenticatedUser user, UUID id) {
        FollowUp followUp = loadAccessible(user, id);
        followUp.complete();
        return FollowUpResponse.of(followUp, Instant.now());
    }

    @Transactional
    public FollowUpResponse reopen(AuthenticatedUser user, UUID id) {
        FollowUp followUp = loadAccessible(user, id);
        followUp.reopen();
        return FollowUpResponse.of(followUp, Instant.now());
    }

    @Transactional
    public void delete(AuthenticatedUser user, UUID id) {
        followUpRepository.delete(loadAccessible(user, id));
    }

    private FollowUp loadAccessible(AuthenticatedUser user, UUID id) {
        FollowUp followUp = followUpRepository.findByIdAndTenantId(id, user.tenantId())
                .orElseThrow(() -> new NotFoundException("Follow-up"));
        if (!user.isAdmin() && !followUp.getAssignee().getId().equals(user.userId())) {
            throw new NotFoundException("Follow-up");
        }
        return followUp;
    }

    /** O follow-up pode apontar para o lead, para a oportunidade ou ambos; a oportunidade define o lead. */
    private void applyLinks(AuthenticatedUser user, FollowUp followUp, FollowUpRequest request) {
        Deal deal = request.dealId() == null ? null : dealService.loadAccessible(user, request.dealId());
        followUp.setDeal(deal);
        if (deal != null) {
            followUp.setLead(deal.getLead());
        } else {
            followUp.setLead(request.leadId() == null ? null : leadService.loadAccessible(user, request.leadId()));
        }
    }

    private User resolveAssignee(AuthenticatedUser user, UUID assigneeId) {
        if (!user.isAdmin() && !assigneeId.equals(user.userId())) {
            throw new BusinessException("FORBIDDEN_ASSIGNMENT",
                    "Apenas o administrador pode criar follow-ups para outros usuários", HttpStatus.FORBIDDEN);
        }
        return userRepository.findByIdAndTenantId(assigneeId, user.tenantId())
                .filter(User::isActive)
                .orElseThrow(() -> new NotFoundException("Responsável"));
    }

    private ZoneId tenantZone(UUID tenantId) {
        return tenantRepository.findById(tenantId).orElseThrow(() -> new NotFoundException("Empresa")).zoneId();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
