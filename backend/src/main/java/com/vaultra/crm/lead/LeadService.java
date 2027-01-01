package com.vaultra.crm.lead;

import com.vaultra.crm.catalog.CatalogItem;
import com.vaultra.crm.catalog.CatalogService;
import com.vaultra.crm.common.Location;
import com.vaultra.crm.common.PhoneNumbers;
import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.common.web.PageResponse;
import com.vaultra.crm.lead.LeadDtos.LeadChange;
import com.vaultra.crm.lead.LeadDtos.LeadReceived;
import com.vaultra.crm.lead.LeadDtos.LeadRequest;
import com.vaultra.crm.lead.LeadDtos.LeadResponse;
import com.vaultra.crm.lead.LeadDtos.LeadSummary;
import com.vaultra.crm.lead.LeadRepository.LastContact;
import com.vaultra.crm.notification.NotificationContent;
import com.vaultra.crm.notification.NotificationService;
import com.vaultra.crm.notification.NotificationType;
import com.vaultra.crm.realtime.RealtimeEvent;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.tenant.Tenant;
import com.vaultra.crm.tenant.TenantRepository;
import com.vaultra.crm.user.MembershipRepository;
import com.vaultra.crm.user.User;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class LeadService {

    private static final int NEW_LEAD_DAYS = 30;
    /** O campo da resposta, que não é uma coluna do lead. */
    private static final String SORT_BY_LAST_CONTACT = "lastContactAt";

    private final LeadRepository leadRepository;
    private final MembershipRepository membershipRepository;
    private final TenantRepository tenantRepository;
    private final CatalogService catalogService;
    private final NotificationService notificationService;
    private final ApplicationEventPublisher events;

    public LeadService(LeadRepository leadRepository, MembershipRepository membershipRepository,
                       TenantRepository tenantRepository, CatalogService catalogService,
                       NotificationService notificationService, ApplicationEventPublisher events) {
        this.leadRepository = leadRepository;
        this.membershipRepository = membershipRepository;
        this.tenantRepository = tenantRepository;
        this.catalogService = catalogService;
        this.notificationService = notificationService;
        this.events = events;
    }

    /** @param byInterest se a busca também procura no nome do interesse. */
    @Transactional(readOnly = true)
    public PageResponse<LeadResponse> search(AuthenticatedUser user, String search, boolean byInterest,
                                             LeadStatus status, LeadSource source, UUID ownerId, UUID interestId,
                                             Pageable pageable) {
        Specification<Lead> spec = Specification.allOf(
                LeadSpecifications.visibleTo(user),
                LeadSpecifications.matches(search, byInterest),
                LeadSpecifications.hasStatus(status),
                LeadSpecifications.hasSource(source),
                LeadSpecifications.ownedBy(ownerId),
                LeadSpecifications.hasInterest(interestId));
        Sort.Order byLastContact = pageable.getSort().getOrderFor(SORT_BY_LAST_CONTACT);
        if (byLastContact != null) {
            spec = spec.and(LeadSpecifications.orderedByLastContact(byLastContact.isAscending()));
            pageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        }
        Page<Lead> page = leadRepository.findAll(spec, pageable);
        Map<UUID, Instant> lastContacts = lastContacts(page.getContent());
        return PageResponse.of(page, lead -> LeadResponse.of(lead, lastContacts.get(lead.getId())));
    }

    @Transactional(readOnly = true)
    public LeadSummary summary(AuthenticatedUser user) {
        Specification<Lead> visible = LeadSpecifications.visibleTo(user);
        Tenant tenant = tenantRepository.findById(user.tenantId()).orElseThrow(() -> new NotFoundException("Empresa"));
        return new LeadSummary(leadRepository.count(visible), leadRepository.count(
                visible.and(LeadSpecifications.createdSince(tenant.startOfLastDays(NEW_LEAD_DAYS)))));
    }

    @Transactional(readOnly = true)
    public LeadResponse get(AuthenticatedUser user, UUID leadId) {
        return toResponse(loadAccessible(user, leadId));
    }

    @Transactional
    public LeadResponse create(AuthenticatedUser user, LeadRequest request) {
        Lead lead = new Lead(user.tenantId(), request.name().trim(), request.source());
        apply(user, lead, request);
        if (request.ownerId() == null) {
            // Cadastro manual: o responsável padrão é quem criou (leads sem responsável vêm do WhatsApp ou do site).
            lead.setOwner(resolveOwner(user, null, user.userId()));
        }
        leadRepository.save(lead);
        notifyAssignment(user, lead);
        publishChange(lead);
        return LeadResponse.of(lead, null);
    }

    @Transactional
    public LeadResponse update(AuthenticatedUser user, UUID leadId, LeadRequest request) {
        Lead lead = loadAccessible(user, leadId);
        User previousOwner = lead.getOwner();
        lead.setName(request.name().trim());
        lead.setSource(request.source());
        apply(user, lead, request);
        if (!Objects.equals(previousOwner, lead.getOwner())) {
            notifyAssignment(user, lead);
            events.publishEvent(new LeadOwnerChanged(lead));
        }
        publishChange(lead);
        return toResponse(lead);
    }

    /** Usado pelo atendimento, que já conferiu a permissão e avisa a pessoa pela conversa. */
    @Transactional
    public void changeOwner(Lead lead, User owner) {
        lead.setOwner(owner);
        events.publishEvent(new LeadOwnerChanged(lead));
        publishChange(lead);
    }

    /**
     * Avisa as telas abertas de um lead que chegou sozinho, sem ninguém da equipe cadastrar.
     *
     * @param conversationId conversa em que ele escreveu; nulo se veio do formulário do site
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void publishReceived(Lead lead, UUID conversationId) {
        publishChange(lead);
        events.publishEvent(new RealtimeEvent(lead.getTenantId(), RealtimeEvent.LEAD_RECEIVED,
                new LeadReceived(lead.getId(), conversationId)));
    }

    /** Usado pelo funil quando uma oportunidade do lead é ganha. */
    @Transactional
    public void markAsCustomer(Lead lead) {
        if (lead.getStatus() != LeadStatus.CUSTOMER) {
            lead.setStatus(LeadStatus.CUSTOMER);
            publishChange(lead);
        }
    }

    @Transactional
    public void delete(AuthenticatedUser user, UUID leadId) {
        Lead lead = loadAccessible(user, leadId);
        publishChange(lead);
        leadRepository.delete(lead);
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

    private LeadResponse toResponse(Lead lead) {
        return LeadResponse.of(lead, lastContacts(List.of(lead)).get(lead.getId()));
    }

    /** Só os leads que já tiveram contato. */
    private Map<UUID, Instant> lastContacts(List<Lead> leads) {
        return leadRepository.findLastContacts(leads.stream().map(Lead::getId).toList()).stream()
                .filter(contact -> contact.getAt() != null)
                .collect(Collectors.toMap(LastContact::getLeadId, LastContact::getAt));
    }

    /** Quem assume o próprio lead não é avisado: o {@code NotificationService} ignora o autor da ação. */
    private void notifyAssignment(AuthenticatedUser user, Lead lead) {
        notificationService.notifyOwner(user.tenantId(), lead.getOwner(), user.userId(),
                NotificationContent.of(NotificationType.LEAD_ASSIGNED, lead.getName(),
                        lead.getInterest() == null ? null : lead.getInterest().getName()).withLead(lead.getId()));
    }

    /** Avisa as telas abertas por SSE, depois do commit. */
    private void publishChange(Lead lead) {
        events.publishEvent(new RealtimeEvent(lead.getTenantId(), RealtimeEvent.LEAD_UPDATED,
                new LeadChange(lead.getId())));
    }

    private void apply(AuthenticatedUser user, Lead lead, LeadRequest request) {
        lead.setPhone(PhoneNumbers.normalize(request.phone()));
        lead.setEmail(blankToNull(request.email()));
        lead.setOccupation(blankToNull(request.occupation()));
        lead.setLocation(new Location(request.city(), request.state()));
        lead.setNotes(blankToNull(request.notes()));
        lead.setInterest(resolveInterest(user, lead, request.interestId()));
        lead.setClientType(request.clientType());
        lead.setEstimatedValue(request.estimatedValue());
        lead.setTimeframe(request.timeframe());
        if (request.status() != null) {
            lead.setStatus(request.status());
        }
        if (request.ownerId() != null) {
            lead.setOwner(resolveOwner(user, lead.getOwner(), request.ownerId()));
        }
    }

    /** Item desativado só pode continuar onde já estava; não pode ser escolhido de novo. */
    private CatalogItem resolveInterest(AuthenticatedUser user, Lead lead, UUID interestId) {
        if (interestId == null) {
            return null;
        }
        if (lead.getInterest() != null && lead.getInterest().getId().equals(interestId)) {
            return lead.getInterest();
        }
        CatalogItem item = catalogService.load(user.tenantId(), interestId);
        if (!item.isActive()) {
            throw new BusinessException("CATALOG_ITEM_INACTIVE", "Este interesse está desativado no catálogo");
        }
        return item;
    }

    /** Quem saiu da equipe só pode continuar onde já era o responsável; não pode ser escolhido de novo. */
    private User resolveOwner(AuthenticatedUser user, User current, UUID ownerId) {
        if (current != null && current.getId().equals(ownerId)) {
            return current;
        }
        if (!user.isAdmin() && !ownerId.equals(user.userId())) {
            throw new BusinessException("FORBIDDEN_ASSIGNMENT",
                    "Apenas o administrador pode atribuir leads a outros usuários", HttpStatus.FORBIDDEN);
        }
        return membershipRepository.findActiveUser(user.tenantId(), ownerId)
                .orElseThrow(() -> new NotFoundException("Responsável"));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
