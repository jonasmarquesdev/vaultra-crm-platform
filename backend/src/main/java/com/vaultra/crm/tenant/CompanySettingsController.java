package com.vaultra.crm.tenant;

import com.vaultra.crm.common.Uf;
import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Dados da empresa (somente administrador). Não há leitura aqui: eles chegam a toda a equipe pelo
 * {@code GET /api/auth/me}.
 */
@RestController
@RequestMapping("/api/settings/company")
@PreAuthorize("hasRole('ADMIN_EMPRESA')")
public class CompanySettingsController {

    private final TenantRepository tenantRepository;

    public CompanySettingsController(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    /** Cidade e UF vazias apagam a localização; só uma das duas é recusado. */
    @PutMapping
    @Transactional
    public CompanyResponse save(AuthenticatedUser user, @Valid @RequestBody CompanyRequest request) {
        String city = request.city() == null || request.city().isBlank() ? null : request.city().trim();
        if ((city == null) != (request.state() == null)) {
            throw new BusinessException("INCOMPLETE_LOCATION", "Informe a cidade e o estado, ou deixe os dois vazios");
        }
        Tenant tenant = tenantRepository.findById(user.tenantId())
                .orElseThrow(() -> new NotFoundException("Empresa"));
        tenant.setLocation(city, request.state());
        return new CompanyResponse(tenant.getCity(), tenant.getState());
    }

    public record CompanyRequest(@Size(max = 80) String city, Uf state) {
    }

    public record CompanyResponse(String city, Uf state) {
    }
}
