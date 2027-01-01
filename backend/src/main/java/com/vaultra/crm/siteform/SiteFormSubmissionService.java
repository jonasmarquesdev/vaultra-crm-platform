package com.vaultra.crm.siteform;

import com.vaultra.crm.catalog.CatalogItem;
import com.vaultra.crm.catalog.CatalogItemRepository;
import com.vaultra.crm.common.PhoneNumbers;
import com.vaultra.crm.common.RateLimiter;
import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.interaction.InteractionService;
import com.vaultra.crm.lead.Lead;
import com.vaultra.crm.lead.LeadRepository;
import com.vaultra.crm.lead.LeadService;
import com.vaultra.crm.lead.LeadSource;
import com.vaultra.crm.notification.NotificationContent;
import com.vaultra.crm.notification.NotificationService;
import com.vaultra.crm.notification.NotificationType;
import com.vaultra.crm.security.TenantLookup;
import com.vaultra.crm.security.TenantScope;
import com.vaultra.crm.siteform.SiteFormDtos.SiteLeadRequest;
import com.vaultra.crm.tenant.Tenant;
import com.vaultra.crm.tenant.TenantRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Transforma o envio do formulário do site em lead. Um telefone que já está em um lead não cria outro: o envio entra no
 * histórico dele, e o cadastro não muda, porque qualquer pessoa pode digitar o telefone de outra.
 * <p>
 * Contra spam, há o campo-armadilha, a lista de domínios e um limite por IP e por formulário. O domínio e o IP vêm de
 * cabeçalhos que um programa pode inventar (o navegador, não); o limite por formulário vale mesmo assim.
 */
@Service
public class SiteFormSubmissionService {

    private static final Logger log = LoggerFactory.getLogger(SiteFormSubmissionService.class);

    static final int MAX_PER_IP = 5;
    static final int MAX_PER_FORM = 60;

    private final RateLimiter limitByIp = new RateLimiter(MAX_PER_IP, Duration.ofMinutes(10));
    private final RateLimiter limitByForm = new RateLimiter(MAX_PER_FORM, Duration.ofHours(1));

    private final SiteFormRepository siteFormRepository;
    private final TenantRepository tenantRepository;
    private final LeadRepository leadRepository;
    private final LeadService leadService;
    private final CatalogItemRepository catalogItemRepository;
    private final InteractionService interactionService;
    private final NotificationService notificationService;
    private final TenantLookup tenantLookup;
    private final TenantScope tenantScope;
    private final TransactionTemplate transactionTemplate;

    public SiteFormSubmissionService(SiteFormRepository siteFormRepository, TenantRepository tenantRepository,
                                     LeadRepository leadRepository, LeadService leadService,
                                     CatalogItemRepository catalogItemRepository,
                                     InteractionService interactionService, NotificationService notificationService,
                                     TenantLookup tenantLookup, TenantScope tenantScope,
                                     TransactionTemplate transactionTemplate) {
        this.siteFormRepository = siteFormRepository;
        this.tenantRepository = tenantRepository;
        this.leadRepository = leadRepository;
        this.leadService = leadService;
        this.catalogItemRepository = catalogItemRepository;
        this.interactionService = interactionService;
        this.notificationService = notificationService;
        this.tenantLookup = tenantLookup;
        this.tenantScope = tenantScope;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * @param origin cabeçalho {@code Origin}: a página de onde saiu o envio
     * @param ip     de quem enviou
     */
    public void receive(String key, String origin, String ip, SiteLeadRequest request) {
        if (request.fellIntoTrap()) {
            return; // o robô recebe a mesma resposta de um envio aceito, para não tentar de outro jeito
        }
        String phone = PhoneNumbers.normalizeWithCountryCode(request.phone());
        if (!PhoneNumbers.isComplete(phone)) {
            throw new BusinessException("INVALID_PHONE", "Informe o telefone com DDD", HttpStatus.BAD_REQUEST);
        }
        if (!limitByIp.tryAcquire(ip, Instant.now())) {
            throw tooManySubmissions();
        }
        transactionTemplate.executeWithoutResult(status -> {
            Tenant tenant = openTenant(key, origin);
            register(tenant.getId(), phone, request);
        });
    }

    private Tenant openTenant(String key, String origin) {
        UUID tenantId = tenantLookup.bySiteFormKey(key).orElseThrow(SiteFormSubmissionService::unavailable);
        tenantScope.bind(tenantId);
        Tenant tenant = tenantRepository.findById(tenantId).filter(found -> !found.isArchived())
                .orElseThrow(SiteFormSubmissionService::unavailable);
        SiteForm form = siteFormRepository.lockByPublicKey(key).filter(SiteForm::isActive)
                .orElseThrow(SiteFormSubmissionService::unavailable);

        Optional<String> domain = SiteDomains.ofOrigin(origin);
        if (domain.filter(form.getAllowedDomains()::contains).isEmpty()) {
            throw new BusinessException("SITE_DOMAIN_NOT_ALLOWED", "O domínio " + domain.orElse("desta página")
                    + " não está liberado. Um administrador pode incluí-lo em Configurações > Formulário do site.",
                    HttpStatus.FORBIDDEN);
        }
        if (!limitByForm.tryAcquire(key, Instant.now())) {
            log.warn("Limite de envios do formulário do site atingido pela empresa {}", tenantId);
            throw tooManySubmissions();
        }
        return tenant;
    }

    private void register(UUID tenantId, String phone, SiteLeadRequest request) {
        Optional<Lead> known = leadRepository.findFirstByTenantIdAndPhoneOrderByCreatedAtAsc(tenantId, phone);
        CatalogItem interest = findInterest(tenantId, request.interestId());
        Lead lead = known.orElseGet(() -> createLead(tenantId, phone, interest, request));

        interactionService.recordFromSite(lead, summary(lead, interest, request));
        if (known.isEmpty()) {
            leadService.publishReceived(lead, null);
        }
        NotificationType type = known.isEmpty() ? NotificationType.LEAD_CREATED : NotificationType.LEAD_RETURNED;
        String message = trimToNull(request.message());
        String detail = message != null || interest == null ? message : interest.getName();
        notificationService.notifyOwner(tenantId, lead.getOwner(), null,
                NotificationContent.of(type, lead.getName(), detail).withLead(lead.getId()));
    }

    /** Sem responsável, como os que chegam pelo WhatsApp: fica visível a toda a equipe. */
    private Lead createLead(UUID tenantId, String phone, CatalogItem interest, SiteLeadRequest request) {
        Lead lead = new Lead(tenantId, request.name().trim(), LeadSource.WEBSITE);
        lead.setPhone(phone);
        lead.setEmail(trimToNull(request.email()));
        if (interest != null && interest.isActive()) {
            lead.setInterest(interest);
        }
        return leadRepository.save(lead);
    }

    private CatalogItem findInterest(UUID tenantId, String interestId) {
        if (interestId == null || interestId.isBlank()) {
            return null;
        }
        try {
            return catalogItemRepository.findByIdAndTenantId(UUID.fromString(interestId.trim()), tenantId).orElse(null);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** O que a pessoa escreveu, mais o que ela informou de diferente do cadastro que já existia. */
    private static String summary(Lead lead, CatalogItem interest, SiteLeadRequest request) {
        List<String> lines = new ArrayList<>();
        String message = trimToNull(request.message());
        lines.add(message == null ? "Pediu contato, sem mensagem." : message);
        if (interest != null) {
            lines.add("Interesse: " + interest.getName() + (interest.isActive() ? "" : " (desativado no catálogo)"));
        }
        String name = request.name().trim();
        if (!name.equalsIgnoreCase(lead.getName())) {
            lines.add("Nome informado: " + name);
        }
        String email = trimToNull(request.email());
        if (email != null && !email.equalsIgnoreCase(lead.getEmail())) {
            lines.add("E-mail informado: " + email);
        }
        return String.join("\n", lines);
    }

    @Scheduled(fixedDelay = 10, timeUnit = TimeUnit.MINUTES)
    void forgetOldSubmissions() {
        Instant now = Instant.now();
        limitByIp.forgetExpired(now);
        limitByForm.forgetExpired(now);
    }

    private static BusinessException unavailable() {
        return new BusinessException("SITE_FORM_UNAVAILABLE", "Este formulário não está recebendo mensagens",
                HttpStatus.NOT_FOUND);
    }

    private static BusinessException tooManySubmissions() {
        return new BusinessException("TOO_MANY_SUBMISSIONS", "Muitos envios seguidos. Tente de novo em alguns minutos",
                HttpStatus.TOO_MANY_REQUESTS);
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
