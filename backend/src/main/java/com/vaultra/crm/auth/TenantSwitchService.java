package com.vaultra.crm.auth;

import com.vaultra.crm.auth.AuthDtos.CreateTenantRequest;
import com.vaultra.crm.auth.AuthDtos.TokenResponse;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

/**
 * Troca da empresa ativa sem novo login: para uma que já existe, para uma recém-criada ou ao sair da equipe da atual.
 * <p>
 * São duas transações porque, com o RLS, cada uma pertence a uma única empresa: o token antigo é revogado na atual e o
 * novo é gravado na de destino. O acesso é conferido antes de revogar, então um pedido recusado mantém a sessão. Se a
 * segunda falhar, a pessoa fica sem sessão e entra de novo: falha fechada. Nesse caso a empresa nova também não é criada.
 */
@Service
public class TenantSwitchService {

    private final AuthService authService;

    public TenantSwitchService(AuthService authService) {
        this.authService = authService;
    }

    public TokenResponse switchTo(String rawRefreshToken, UUID tenantId) {
        UUID userId = authService.leaveTenant(rawRefreshToken, tenantId);
        return authService.enterTenant(userId, tenantId);
    }

    public TokenResponse createAndEnter(CreateTenantRequest request) {
        UUID userId = authService.leaveToNewTenant(request.refreshToken());
        return authService.createTenant(userId, request);
    }

    /** @return a sessão na próxima empresa da pessoa, ou vazio se aquela era a única */
    public Optional<TokenResponse> leaveTeam(String rawRefreshToken) {
        AuthService.Departure departure = authService.leaveTeam(rawRefreshToken);
        return Optional.ofNullable(departure.nextTenantId())
                .map(tenantId -> authService.enterTenant(departure.userId(), tenantId));
    }
}
