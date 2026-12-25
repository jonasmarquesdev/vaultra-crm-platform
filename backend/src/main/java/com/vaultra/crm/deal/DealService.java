package com.vaultra.crm.deal;

import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.deal.DealDtos.DealMatch;
import com.vaultra.crm.deal.DealDtos.DealRequest;
import com.vaultra.crm.deal.DealDtos.DealResponse;
import com.vaultra.crm.lead.LeadService;
import com.vaultra.crm.lead.LeadStatus;
import com.vaultra.crm.notification.NotificationContent;
import com.vaultra.crm.notification.NotificationService;
import com.vaultra.crm.notification.NotificationType;
import com.vaultra.crm.pipeline.PipelineService;
import com.vaultra.crm.pipeline.PipelineStage;
import com.vaultra.crm.pipeline.StageType;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.user.MembershipRepository;
import com.vaultra.crm.user.User;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class DealService {

    private final DealRepository dealRepository;
    private final LeadService leadService;
    private final PipelineService pipelineService;
    private final MembershipRepository membershipRepository;
    private final NotificationService notificationService;

    public DealService(DealRepository dealRepository, LeadService leadService, PipelineService pipelineService,
                       MembershipRepository membershipRepository, NotificationService notificationService) {
        this.dealRepository = dealRepository;
        this.leadService = leadService;
        this.pipelineService = pipelineService;
        this.membershipRepository = membershipRepository;
        this.notificationService = notificationService;
    }

    /** Administrador vê o funil da empresa (opcionalmente filtrado por responsável); os demais, apenas o próprio. */
    @Transactional(readOnly = true)
    public List<DealResponse> board(AuthenticatedUser user, UUID ownerId, UUID leadId) {
        UUID effectiveOwner = user.isAdmin() ? ownerId : user.userId();
        return dealRepository.findBoard(user.tenantId(), effectiveOwner, leadId).stream()
                .map(DealResponse::of)
                .toList();
    }

    /** Busca pelo título ou pelo nome do lead, com a mesma visibilidade de {@link #board}. */
    @Transactional(readOnly = true)
    public List<DealMatch> search(AuthenticatedUser user, String term, Pageable pageable) {
        UUID ownerId = user.isAdmin() ? null : user.userId();
        return dealRepository.search(user.tenantId(), ownerId, term, pageable).stream()
                .map(DealMatch::of)
                .toList();
    }

    @Transactional(readOnly = true)
    public DealResponse get(AuthenticatedUser user, UUID dealId) {
        return DealResponse.of(loadAccessible(user, dealId));
    }

    @Transactional
    public DealResponse create(AuthenticatedUser user, DealRequest request) {
        PipelineStage stage = request.stageId() == null
                ? pipelineService.firstOpenStage(user.tenantId())
                : pipelineService.get(user.tenantId(), request.stageId());
        Deal deal = new Deal(user.tenantId(), request.title().trim(), leadService.loadAccessible(user, request.leadId()), stage);
        deal.setValue(request.value());
        deal.setExpectedCloseDate(request.expectedCloseDate());
        deal.setOwner(resolveOwner(user, null, request.ownerId() == null ? user.userId() : request.ownerId()));
        dealRepository.save(deal);
        registerWin(user, deal, false);
        return flushed(deal);
    }

    @Transactional
    public DealResponse update(AuthenticatedUser user, UUID dealId, DealRequest request) {
        Deal deal = loadAccessible(user, dealId);
        boolean alreadyWon = isWon(deal);
        deal.setTitle(request.title().trim());
        deal.setValue(request.value());
        deal.setExpectedCloseDate(request.expectedCloseDate());
        if (!deal.getLead().getId().equals(request.leadId())) {
            deal.setLead(leadService.loadAccessible(user, request.leadId()));
        }
        if (request.stageId() != null && !deal.getStage().getId().equals(request.stageId())) {
            deal.moveTo(pipelineService.get(user.tenantId(), request.stageId()));
        }
        if (request.ownerId() != null) {
            deal.setOwner(resolveOwner(user, deal.getOwner(), request.ownerId()));
        }
        registerWin(user, deal, alreadyWon);
        return flushed(deal);
    }

    /** Movimentação no Kanban do funil. */
    @Transactional
    public DealResponse moveToStage(AuthenticatedUser user, UUID dealId, UUID stageId) {
        Deal deal = loadAccessible(user, dealId);
        boolean alreadyWon = isWon(deal);
        deal.moveTo(pipelineService.get(user.tenantId(), stageId));
        registerWin(user, deal, alreadyWon);
        return flushed(deal);
    }

    /** Grava antes de responder: só no flush a oportunidade recebe as datas de criação e de atualização. */
    private DealResponse flushed(Deal deal) {
        dealRepository.flush();
        return DealResponse.of(deal);
    }

    @Transactional
    public void delete(AuthenticatedUser user, UUID dealId) {
        dealRepository.delete(loadAccessible(user, dealId));
    }

    @Transactional(readOnly = true)
    public Deal loadAccessible(AuthenticatedUser user, UUID dealId) {
        Deal deal = dealRepository.findByIdAndTenantId(dealId, user.tenantId())
                .orElseThrow(() -> new NotFoundException("Oportunidade"));
        if (!user.isAdmin() && (deal.getOwner() == null || !deal.getOwner().getId().equals(user.userId()))) {
            throw new NotFoundException("Oportunidade");
        }
        return deal;
    }

    /**
     * Oportunidade em "Fechado Ganho" transforma o lead em cliente, que passa a aparecer no pós-venda. Ao entrar na
     * etapa, os administradores são avisados; editar um negócio que já estava ganho não avisa de novo.
     */
    private void registerWin(AuthenticatedUser user, Deal deal, boolean alreadyWon) {
        if (!isWon(deal)) {
            return;
        }
        deal.getLead().setStatus(LeadStatus.CUSTOMER);
        if (!alreadyWon) {
            notificationService.notifyAdmins(user.tenantId(), user.userId(),
                    NotificationContent.of(NotificationType.DEAL_WON, deal.getLead().getName(), deal.getTitle())
                            .withAmount(deal.getValue())
                            .withDeal(deal.getId()));
        }
    }

    private static boolean isWon(Deal deal) {
        return deal.getStage().getType() == StageType.WON;
    }

    /** Quem saiu da equipe só pode continuar onde já era o responsável; não pode ser escolhido de novo. */
    private User resolveOwner(AuthenticatedUser user, User current, UUID ownerId) {
        if (current != null && current.getId().equals(ownerId)) {
            return current;
        }
        if (!user.isAdmin() && !ownerId.equals(user.userId())) {
            throw new BusinessException("FORBIDDEN_ASSIGNMENT",
                    "Apenas o administrador pode atribuir oportunidades a outros usuários", HttpStatus.FORBIDDEN);
        }
        return membershipRepository.findActiveUser(user.tenantId(), ownerId)
                .orElseThrow(() -> new NotFoundException("Responsável"));
    }
}
