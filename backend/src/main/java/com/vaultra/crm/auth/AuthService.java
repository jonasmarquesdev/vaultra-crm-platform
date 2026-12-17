package com.vaultra.crm.auth;

import com.vaultra.crm.auth.AuthDtos.LoginRequest;
import com.vaultra.crm.auth.AuthDtos.MeResponse;
import com.vaultra.crm.auth.AuthDtos.RegisterRequest;
import com.vaultra.crm.auth.AuthDtos.TokenResponse;
import com.vaultra.crm.catalog.CatalogService;
import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.config.AppProperties;
import com.vaultra.crm.pipeline.PipelineService;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.security.JwtService;
import com.vaultra.crm.security.TenantLookup;
import com.vaultra.crm.security.TenantScope;
import com.vaultra.crm.tenant.Tenant;
import com.vaultra.crm.tenant.TenantRepository;
import com.vaultra.crm.user.Role;
import com.vaultra.crm.user.User;
import com.vaultra.crm.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class AuthService {

    private static final String INVALID_CREDENTIALS = "E-mail ou senha inválidos";
    private static final Duration REUSE_GRACE_PERIOD = Duration.ofSeconds(30);

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PipelineService pipelineService;
    private final CatalogService catalogService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AppProperties properties;
    private final TenantLookup tenantLookup;
    private final TenantScope tenantScope;
    private final SecureRandom random = new SecureRandom();

    public AuthService(TenantRepository tenantRepository, UserRepository userRepository,
                       RefreshTokenRepository refreshTokenRepository, PipelineService pipelineService,
                       CatalogService catalogService, PasswordEncoder passwordEncoder, JwtService jwtService,
                       AppProperties properties, TenantLookup tenantLookup, TenantScope tenantScope) {
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.pipelineService = pipelineService;
        this.catalogService = catalogService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.properties = properties;
        this.tenantLookup = tenantLookup;
        this.tenantScope = tenantScope;
    }

    /**
     * Cria a empresa (assinatura INCOMPLETE), o primeiro usuário como ADMIN_EMPRESA, o funil padrão e o catálogo
     * inicial de interesses (itens editados no cadastro, o preset escolhido ou o padrão).
     */
    @Transactional
    public TokenResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (tenantLookup.byUserEmail(email).isPresent()) {
            throw new BusinessException("EMAIL_IN_USE", "Já existe uma conta com este e-mail", HttpStatus.CONFLICT);
        }
        Tenant tenant = tenantRepository.save(new Tenant(request.companyName().trim(),
                properties.billing().defaultTimezone(), properties.billing().defaultSeats()));
        // O id já existe, mas os INSERTs só saem no flush: a empresa nova vale para todos eles.
        tenantScope.bind(tenant.getId());
        User admin = userRepository.save(new User(tenant.getId(), request.name().trim(), email,
                passwordEncoder.encode(request.password()), Role.ADMIN_EMPRESA));
        pipelineService.createDefaultStages(tenant.getId());
        catalogService.createInitialCatalog(tenant.getId(), request.catalogPreset(), request.catalogItems());
        admin.registerLogin();
        return issueTokens(admin, tenant);
    }

    /** Sem empresa para o e-mail, nada é vinculado e a busca abaixo não encontra ninguém (RLS). */
    @Transactional
    public TokenResponse login(LoginRequest request) {
        String email = request.email().trim();
        tenantLookup.byUserEmail(email).ifPresent(tenantScope::bind);
        User user = userRepository.findByEmailIgnoreCase(email)
                .filter(User::isActive)
                .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
                .orElseThrow(() -> new BusinessException("INVALID_CREDENTIALS", INVALID_CREDENTIALS,
                        HttpStatus.UNAUTHORIZED));
        user.registerLogin();
        return issueTokens(user, loadTenant(user));
    }

    /**
     * Rotação de refresh token: cada uso revoga o token atual e emite outro. Se um token já revogado for
     * reapresentado (possível vazamento), todas as sessões do usuário são encerradas.
     */
    @Transactional(noRollbackFor = BusinessException.class)
    public TokenResponse refresh(String rawRefreshToken) {
        String tokenHash = hash(rawRefreshToken);
        tenantLookup.byRefreshTokenHash(tokenHash).ifPresent(tenantScope::bind);
        RefreshToken current = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(AuthService::invalidSession);

        if (current.getRevokedAt() != null) {
            // Tolerância para requisições paralelas do mesmo navegador que usaram o token ao mesmo tempo.
            if (current.getRevokedAt().isBefore(Instant.now().minus(REUSE_GRACE_PERIOD))) {
                refreshTokenRepository.revokeAllForUser(current.getUserId(), Instant.now());
            }
            throw invalidSession();
        }
        if (!current.isUsable(Instant.now())) {
            throw invalidSession();
        }

        User user = userRepository.findById(current.getUserId())
                .filter(User::isActive)
                .orElseThrow(AuthService::invalidSession);
        current.revoke();
        return issueTokens(user, loadTenant(user));
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        String tokenHash = hash(rawRefreshToken);
        tenantLookup.byRefreshTokenHash(tokenHash).ifPresent(tenantScope::bind);
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(RefreshToken::revoke);
    }

    @Transactional(readOnly = true)
    public MeResponse me(AuthenticatedUser authenticated) {
        User user = userRepository.findByIdAndTenantId(authenticated.userId(), authenticated.tenantId())
                .orElseThrow(() -> new NotFoundException("Usuário"));
        return MeResponse.of(user, loadTenant(user));
    }

    /** Remove diariamente tokens expirados há mais de 7 dias, de todas as empresas. */
    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void purgeExpiredRefreshTokens() {
        refreshTokenRepository.purgeExpiredBefore(Instant.now().minus(Duration.ofDays(7)));
    }

    private TokenResponse issueTokens(User user, Tenant tenant) {
        JwtService.IssuedAccessToken accessToken = jwtService.issue(user);

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String rawRefreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant refreshExpiresAt = Instant.now().plus(properties.jwt().refreshTokenTtl());
        refreshTokenRepository.save(new RefreshToken(user.getId(), user.getTenantId(), hash(rawRefreshToken),
                refreshExpiresAt));

        return new TokenResponse(accessToken.value(), accessToken.expiresAt(), rawRefreshToken, refreshExpiresAt,
                MeResponse.of(user, tenant));
    }

    private Tenant loadTenant(User user) {
        return tenantRepository.findById(user.getTenantId()).orElseThrow(() -> new NotFoundException("Empresa"));
    }

    private static BusinessException invalidSession() {
        return new BusinessException("INVALID_REFRESH_TOKEN", "Sessão expirada. Faça login novamente.",
                HttpStatus.UNAUTHORIZED);
    }

    private static String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
