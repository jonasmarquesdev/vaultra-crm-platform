package com.vaultra.crm.auth;

import com.vaultra.crm.auth.AuthDtos.CreateTenantRequest;
import com.vaultra.crm.auth.AuthDtos.LoginRequest;
import com.vaultra.crm.auth.AuthDtos.MeResponse;
import com.vaultra.crm.auth.AuthDtos.RefreshRequest;
import com.vaultra.crm.auth.AuthDtos.RegisterRequest;
import com.vaultra.crm.auth.AuthDtos.SwitchTenantRequest;
import com.vaultra.crm.auth.AuthDtos.TokenResponse;
import com.vaultra.crm.catalog.CatalogDtos.PresetResponse;
import com.vaultra.crm.catalog.CatalogPreset;
import com.vaultra.crm.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final TenantSwitchService tenantSwitchService;

    public AuthController(AuthService authService, TenantSwitchService tenantSwitchService) {
        this.authService = authService;
        this.tenantSwitchService = tenantSwitchService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public TokenResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    /** Sugestões de catálogo exibidas na tela de cadastro (público: o usuário ainda não tem conta). */
    @GetMapping("/catalog-presets")
    public List<PresetResponse> catalogPresets() {
        return Arrays.stream(CatalogPreset.values()).map(PresetResponse::of).toList();
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    /** Troca a empresa ativa: devolve tokens da nova e revoga o atual. Como o refresh, identifica-se pelo corpo. */
    @PostMapping("/switch-tenant")
    public TokenResponse switchTenant(@Valid @RequestBody SwitchTenantRequest request) {
        return tenantSwitchService.switchTo(request.refreshToken(), request.tenantId());
    }

    /** O administrador cria mais uma empresa com a mesma conta e entra nela. Também revoga o token atual. */
    @PostMapping("/create-tenant")
    @ResponseStatus(HttpStatus.CREATED)
    public TokenResponse createTenant(@Valid @RequestBody CreateTenantRequest request) {
        return tenantSwitchService.createAndEnter(request);
    }

    /** A pessoa sai da empresa ativa e entra na próxima de que participa. Se não houver outra, responde 204: sem sessão. */
    @PostMapping("/leave-team")
    public ResponseEntity<TokenResponse> leaveTeam(@Valid @RequestBody RefreshRequest request) {
        return tenantSwitchService.leaveTeam(request.refreshToken())
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.refreshToken());
    }

    @GetMapping("/me")
    public MeResponse me(AuthenticatedUser user) {
        return authService.me(user);
    }
}
