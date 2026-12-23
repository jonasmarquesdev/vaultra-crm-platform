package com.vaultra.crm.auth;

import com.vaultra.crm.catalog.CatalogPreset;
import com.vaultra.crm.catalog.CatalogService;
import com.vaultra.crm.common.Uf;
import com.vaultra.crm.tenant.SubscriptionStatus;
import com.vaultra.crm.tenant.Tenant;
import com.vaultra.crm.user.AccountDirectory.ActiveTenant;
import com.vaultra.crm.user.Membership;
import com.vaultra.crm.user.Role;
import com.vaultra.crm.user.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {
    }

    /**
     * @param catalogPreset sugestão inicial do catálogo de interesses (opcional; padrão {@link CatalogPreset#DEFAULT}).
     * @param catalogItems  itens do catálogo já editados na tela de cadastro (opcional; se vier vazio, vale o preset).
     */
    public record RegisterRequest(
            @NotBlank @Size(max = 160) String companyName,
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            CatalogPreset catalogPreset,
            @Size(max = CatalogService.MAX_ITEMS) List<@Size(max = 80) String> catalogItems
    ) {
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }

    /** @param tenantId empresa de destino; a pessoa precisa ter vínculo ativo com ela */
    public record SwitchTenantRequest(@NotBlank String refreshToken, @NotNull UUID tenantId) {
    }

    /**
     * Nova empresa de quem já tem conta.
     *
     * @param catalogPreset ver {@link RegisterRequest}
     * @param catalogItems  ver {@link RegisterRequest}
     */
    public record CreateTenantRequest(
            @NotBlank String refreshToken,
            @NotBlank @Size(max = 160) String companyName,
            CatalogPreset catalogPreset,
            @Size(max = CatalogService.MAX_ITEMS) List<@Size(max = 80) String> catalogItems
    ) {
    }

    public record TokenResponse(
            String accessToken,
            Instant accessTokenExpiresAt,
            String refreshToken,
            Instant refreshTokenExpiresAt,
            MeResponse user
    ) {
    }

    /**
     * @param role     perfil na empresa ativa
     * @param jobTitle cargo na empresa ativa, ou nulo
     * @param tenant   empresa ativa: todos os dados da sessão são dela
     * @param tenants  empresas em que a pessoa pode entrar, incluindo a ativa
     */
    public record MeResponse(UUID id, String name, String email, Role role, String jobTitle,
                             TenantSummary tenant, List<ActiveTenant> tenants) {

        public static MeResponse of(Membership membership, Tenant tenant, List<ActiveTenant> tenants) {
            User user = membership.getUser();
            return new MeResponse(user.getId(), user.getName(), user.getEmail(), membership.getRole(),
                    membership.getJobTitle(),
                    new TenantSummary(tenant.getId(), tenant.getName(), tenant.getCity(), tenant.getState(),
                            tenant.getSubscriptionStatus(), tenant.getSeatLimit(), tenant.getTimezone(),
                            tenant.getPurgeAt()),
                    tenants);
        }
    }

    /**
     * @param city    opcional, sempre junto com {@code state}
     * @param purgeAt quando os dados serão apagados; nulo se a empresa não foi excluída
     */
    public record TenantSummary(UUID id, String name, String city, Uf state, SubscriptionStatus subscriptionStatus,
                                int seatLimit, String timezone, Instant purgeAt) {
    }
}
