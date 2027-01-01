package com.vaultra.crm.siteform;

import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.config.AppProperties;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.siteform.SiteFormDtos.SiteFormRequest;
import com.vaultra.crm.siteform.SiteFormDtos.SiteFormResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Configuração do formulário do site (somente administrador). O primeiro salvamento cria a chave da empresa. */
@RestController
@RequestMapping("/api/settings/site-form")
@PreAuthorize("hasRole('ADMIN_EMPRESA')")
public class SiteFormSettingsController {

    private final SiteFormRepository repository;
    private final String publicApiUrl;

    public SiteFormSettingsController(SiteFormRepository repository, AppProperties properties) {
        this.repository = repository;
        this.publicApiUrl = properties.publicApiUrl().replaceFirst("/+$", "");
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<SiteFormResponse> get(AuthenticatedUser user) {
        return repository.findByTenantId(user.tenantId())
                .map(form -> ResponseEntity.ok(toResponse(form)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping
    @Transactional
    public SiteFormResponse save(AuthenticatedUser user, @Valid @RequestBody SiteFormRequest request) {
        SiteForm form = repository.findByTenantId(user.tenantId()).orElseGet(() -> new SiteForm(user.tenantId()));
        form.setAllowedDomains(request.domains().stream().map(SiteDomains::parse).distinct().toList());
        form.setActive(request.active());
        return toResponse(repository.save(form));
    }

    /** Troca a chave, para quando o código do formulário foi parar onde não devia. */
    @PostMapping("/key")
    @Transactional
    public SiteFormResponse renewKey(AuthenticatedUser user) {
        SiteForm form = repository.findByTenantId(user.tenantId())
                .orElseThrow(() -> new NotFoundException("Formulário do site"));
        form.renewKey();
        return toResponse(form);
    }

    private SiteFormResponse toResponse(SiteForm form) {
        return SiteFormResponse.of(form, publicApiUrl);
    }
}
