package com.vaultra.crm.tenant;

import com.vaultra.crm.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/** Exclusão da empresa ativa e desistência dela dentro do prazo (somente administrador). Funciona sem assinatura. */
@RestController
@RequestMapping("/api/settings/company/deletion")
@PreAuthorize("hasRole('ADMIN_EMPRESA')")
public class TenantDeletionController {

    private final TenantDeletionService deletionService;

    public TenantDeletionController(TenantDeletionService deletionService) {
        this.deletionService = deletionService;
    }

    @PostMapping
    public DeletionResponse delete(AuthenticatedUser user, @Valid @RequestBody DeletionRequest request) {
        return new DeletionResponse(deletionService.archive(user, request.companyName()));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restore(AuthenticatedUser user) {
        deletionService.restore(user);
    }

    /** @param companyName nome da empresa, digitado para confirmar */
    public record DeletionRequest(@NotBlank String companyName) {
    }

    /** @param purgeAt quando os dados serão apagados; até lá, dá para restaurar */
    public record DeletionResponse(Instant purgeAt) {
    }
}
