package com.vaultra.crm.auth;

import com.vaultra.crm.auth.AuthDtos.LoginRequest;
import com.vaultra.crm.auth.AuthDtos.MeResponse;
import com.vaultra.crm.auth.AuthDtos.RefreshRequest;
import com.vaultra.crm.auth.AuthDtos.RegisterRequest;
import com.vaultra.crm.auth.AuthDtos.TokenResponse;
import com.vaultra.crm.catalog.CatalogDtos.PresetResponse;
import com.vaultra.crm.catalog.CatalogPreset;
import com.vaultra.crm.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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

    public AuthController(AuthService authService) {
        this.authService = authService;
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
