package com.vaultra.crm.auth;

import com.vaultra.crm.auth.AuthDtos.CreateTenantRequest;
import com.vaultra.crm.auth.AuthDtos.LoginRequest;
import com.vaultra.crm.auth.AuthDtos.MeResponse;
import com.vaultra.crm.auth.AuthDtos.RegisterRequest;
import com.vaultra.crm.auth.AuthDtos.TokenResponse;
import com.vaultra.crm.catalog.CatalogPreset;
import com.vaultra.crm.catalog.CatalogService;
import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.config.AppProperties;
import com.vaultra.crm.notification.NotificationContent;
import com.vaultra.crm.notification.NotificationService;
import com.vaultra.crm.notification.NotificationType;
import com.vaultra.crm.pipeline.PipelineService;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.security.JwtService;
import com.vaultra.crm.security.TenantLookup;
import com.vaultra.crm.security.TenantScope;
import com.vaultra.crm.tenant.Tenant;
import com.vaultra.crm.tenant.TenantRepository;
import com.vaultra.crm.user.AccountDirectory;
import com.vaultra.crm.user.AccountDirectory.IdleAccount;
import com.vaultra.crm.user.Membership;
import com.vaultra.crm.user.MembershipRepository;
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
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private static final String INVALID_CREDENTIALS = "E-mail ou senha inválidos";
    private static final Duration REUSE_GRACE_PERIOD = Duration.ofSeconds(30);

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final MembershipRepository membershipRepository;
    private final AccountDirectory accountDirectory;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PipelineService pipelineService;
    private final CatalogService catalogService;
    private final NotificationService notificationService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AppProperties properties;
    private final TenantLookup tenantLookup;
    private final TenantScope tenantScope;
    private final SecureRandom random = new SecureRandom();

    public AuthService(TenantRepository tenantRepository, UserRepository userRepository,
                       MembershipRepository membershipRepository, AccountDirectory accountDirectory,
                       RefreshTokenRepository refreshTokenRepository, PipelineService pipelineService,
                       CatalogService catalogService, NotificationService notificationService,
                       PasswordEncoder passwordEncoder, JwtService jwtService, AppProperties properties,
                       TenantLookup tenantLookup, TenantScope tenantScope) {
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.accountDirectory = accountDirectory;
        this.refreshTokenRepository = refreshTokenRepository;
        this.pipelineService = pipelineService;
        this.catalogService = catalogService;
        this.notificationService = notificationService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.properties = properties;
        this.tenantLookup = tenantLookup;
        this.tenantScope = tenantScope;
    }

    /**
     * Cria a empresa (assinatura INCOMPLETE), o primeiro usuário como ADMIN_EMPRESA, o funil padrão e o catálogo
     * inicial de interesses (itens editados no cadastro, o preset escolhido ou o padrão).
     * <p>
     * Quem já tem conta, mas não está ativo em nenhuma empresa, também se cadastra por aqui, com a senha de sempre: a
     * empresa nova fica na conta que já existe, que mantém o nome.
     */
    @Transactional
    public TokenResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        Optional<UUID> existingId = findExistingAccount(email, request.password());
        Tenant tenant = openTenant(request.companyName(), request.catalogPreset(), request.catalogItems());
        User user = existingId.map(userRepository::getReferenceById)
                .orElseGet(() -> userRepository.save(new User(request.name().trim(), email,
                        passwordEncoder.encode(request.password()))));
        return enterAsAdmin(user, tenant);
    }

    /**
     * Vazio se o e-mail está livre. A recusa é a mesma para senha errada e para quem ainda participa de alguma empresa:
     * a resposta não revela a situação da conta.
     */
    private Optional<UUID> findExistingAccount(String email, String password) {
        if (accountDirectory.findUserIdByEmail(email).isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(accountDirectory.findAccountWithoutTenant(email)
                .filter(account -> passwordEncoder.matches(password, account.passwordHash()))
                .map(IdleAccount::id)
                .orElseThrow(() -> new BusinessException("EMAIL_IN_USE", "Já existe uma conta com este e-mail. Se você "
                        + "é administrador, entre e use \"Criar empresa\" no menu da empresa. Se não participa mais de "
                        + "nenhuma empresa, cadastre com a senha que já usava.", HttpStatus.CONFLICT)));
    }

    /** Quem participa de várias empresas entra na última usada e troca pelo seletor (ver {@link TenantSwitchService}). */
    @Transactional
    public TokenResponse login(LoginRequest request) {
        String email = request.email().trim();
        Membership membership = tenantLookup.byLoginEmail(email)
                .flatMap(tenantId -> {
                    tenantScope.bind(tenantId);
                    return membershipRepository.findActiveByEmail(tenantId, email);
                })
                .filter(candidate -> passwordEncoder.matches(request.password(),
                        candidate.getUser().getPasswordHash()))
                .orElseThrow(() -> new BusinessException("INVALID_CREDENTIALS", INVALID_CREDENTIALS,
                        HttpStatus.UNAUTHORIZED));
        membership.registerLogin();
        return issueTokens(membership, loadTenant(membership.getTenantId()));
    }

    /**
     * Rotação de refresh token: cada uso revoga o token atual e emite outro, para a mesma empresa. Numa empresa excluída,
     * só os administradores continuam, para poder restaurá-la.
     */
    @Transactional(noRollbackFor = BusinessException.class)
    public TokenResponse refresh(String rawRefreshToken) {
        RefreshToken current = loadUsable(rawRefreshToken);
        Membership membership = membershipRepository
                .findByTenantIdAndUserIdAndActiveTrue(current.getTenantId(), current.getUserId())
                .orElseThrow(AuthService::invalidSession);
        Tenant tenant = loadTenant(membership.getTenantId());
        if (tenant.isArchived() && membership.getRole() != Role.ADMIN_EMPRESA) {
            throw invalidSession();
        }
        current.revoke();
        return issueTokens(membership, tenant);
    }

    /**
     * Primeira metade da troca de empresa, na transação da empresa atual: confere o destino e revoga o token.
     *
     * @return a pessoa dona da sessão
     */
    @Transactional(noRollbackFor = BusinessException.class)
    UUID leaveTenant(String rawRefreshToken, UUID nextTenantId) {
        RefreshToken current = loadUsable(rawRefreshToken);
        boolean canEnter = accountDirectory.activeTenantsOf(current.getUserId()).stream()
                .anyMatch(tenant -> tenant.id().equals(nextTenantId));
        if (!canEnter) {
            throw tenantUnavailable();
        }
        current.revoke();
        return current.getUserId();
    }

    /** Segunda metade da troca, na transação da nova empresa. Só depois de {@link #leaveTenant}, que prova a sessão. */
    @Transactional
    TokenResponse enterTenant(UUID userId, UUID tenantId) {
        tenantScope.bind(tenantId);
        Membership membership = membershipRepository.findByTenantIdAndUserIdAndActiveTrue(tenantId, userId)
                .orElseThrow(AuthService::tenantUnavailable);
        membership.registerLogin();
        return issueTokens(membership, loadTenant(tenantId));
    }

    /**
     * Primeira metade da criação de outra empresa, na transação da atual: confere o perfil e revoga o token. Só o
     * administrador da empresa ativa cria outra, e uma por vez até ativar a assinatura. O perfil vem do banco, e não do
     * access token, que pode estar defasado.
     *
     * @return a pessoa dona da sessão
     */
    @Transactional(noRollbackFor = BusinessException.class)
    UUID leaveToNewTenant(String rawRefreshToken) {
        RefreshToken current = loadUsable(rawRefreshToken);
        Membership membership = membershipRepository
                .findByTenantIdAndUserIdAndActiveTrue(current.getTenantId(), current.getUserId())
                .orElseThrow(AuthService::invalidSession);
        if (membership.getRole() != Role.ADMIN_EMPRESA) {
            throw new BusinessException("FORBIDDEN", "Apenas o administrador pode criar outra empresa",
                    HttpStatus.FORBIDDEN);
        }
        // Sem cobrança (ambiente local), nenhuma assinatura chega a ser ativada: o limite só atrapalharia.
        if (properties.billing().enforceSubscription()
                && accountDirectory.countPendingTenantsOf(current.getUserId()) > 0) {
            throw new BusinessException("PENDING_TENANT", "Você já tem uma empresa aguardando ativação. Ative a "
                    + "assinatura dela antes de criar outra.", HttpStatus.CONFLICT);
        }
        current.revoke();
        return current.getUserId();
    }

    /** Segunda metade da criação, na transação da nova empresa. Só depois de {@link #leaveToNewTenant}. */
    @Transactional
    TokenResponse createTenant(UUID userId, CreateTenantRequest request) {
        Tenant tenant = openTenant(request.companyName(), request.catalogPreset(), request.catalogItems());
        return enterAsAdmin(userRepository.getReferenceById(userId), tenant);
    }

    /**
     * A pessoa sai da equipe da empresa da sessão. É o mesmo que um administrador desativá-la: libera o assento e mantém
     * os registros no nome dela. As outras sessões dela nesta empresa param na próxima renovação. Os administradores são
     * avisados, para poderem redistribuir os registros.
     */
    @Transactional(noRollbackFor = BusinessException.class)
    Departure leaveTeam(String rawRefreshToken) {
        RefreshToken current = loadUsable(rawRefreshToken);
        Membership membership = membershipRepository
                .findByTenantIdAndUserIdAndActiveTrue(current.getTenantId(), current.getUserId())
                .orElseThrow(AuthService::invalidSession);
        if (membership.getRole() == Role.ADMIN_EMPRESA
                && membershipRepository.lockActiveAdmins(current.getTenantId()).size() < 2) {
            throw new BusinessException("LAST_ADMIN", "Você é o único administrador desta empresa. Antes de sair, torne "
                    + "outra pessoa administradora na tela Equipe.", HttpStatus.CONFLICT);
        }
        membership.setActive(false);
        // Flush: a próxima empresa é procurada por SQL e não pode ser esta.
        membershipRepository.saveAndFlush(membership);
        current.revoke();
        notificationService.notifyAdmins(current.getTenantId(), current.getUserId(),
                NotificationContent.of(NotificationType.MEMBER_LEFT, membership.getUser().getName(), null));
        return new Departure(current.getUserId(),
                tenantLookup.byLoginEmail(membership.getUser().getEmail()).orElse(null));
    }

    /** @param nextTenantId empresa que o login abriria agora; nulo se a pessoa não participa de mais nenhuma */
    record Departure(UUID userId, UUID nextTenantId) {
    }

    /** Cria a empresa com o funil e o catálogo iniciais e passa a transação para ela. */
    private Tenant openTenant(String name, CatalogPreset catalogPreset, List<String> catalogItems) {
        Tenant tenant = tenantRepository.save(new Tenant(name.trim(),
                properties.billing().defaultTimezone(), properties.billing().defaultSeats()));
        // O id já existe, mas os INSERTs só saem no flush: a empresa nova vale para todos eles.
        tenantScope.bind(tenant.getId());
        pipelineService.createDefaultStages(tenant.getId());
        catalogService.createInitialCatalog(tenant.getId(), catalogPreset, catalogItems);
        return tenant;
    }

    private TokenResponse enterAsAdmin(User user, Tenant tenant) {
        Membership admin = new Membership(tenant.getId(), user, Role.ADMIN_EMPRESA);
        admin.registerLogin();
        // Flush: a lista de empresas da resposta é lida por SQL e precisa encontrar este vínculo. E só com ele o RLS
        // deixa ler o nome de quem já tinha conta.
        return issueTokens(membershipRepository.saveAndFlush(admin), tenant);
    }

    /**
     * Valida o token e define a empresa dele na transação. Se um token já revogado for reapresentado (possível
     * vazamento), todas as sessões da pessoa são encerradas, em todas as empresas.
     */
    private RefreshToken loadUsable(String rawRefreshToken) {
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
        return current;
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        String tokenHash = hash(rawRefreshToken);
        tenantLookup.byRefreshTokenHash(tokenHash).ifPresent(tenantScope::bind);
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(RefreshToken::revoke);
    }

    @Transactional(readOnly = true)
    public MeResponse me(AuthenticatedUser authenticated) {
        Membership membership = membershipRepository
                .findByTenantIdAndUserId(authenticated.tenantId(), authenticated.userId())
                .orElseThrow(() -> new NotFoundException("Usuário"));
        return describe(membership, loadTenant(authenticated.tenantId()));
    }

    /** Remove diariamente tokens expirados há mais de 7 dias, de todas as empresas. */
    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void purgeExpiredRefreshTokens() {
        refreshTokenRepository.purgeExpiredBefore(Instant.now().minus(Duration.ofDays(7)));
    }

    private TokenResponse issueTokens(Membership membership, Tenant tenant) {
        JwtService.IssuedAccessToken accessToken = jwtService.issue(membership);

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String rawRefreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant refreshExpiresAt = Instant.now().plus(properties.jwt().refreshTokenTtl());
        refreshTokenRepository.save(new RefreshToken(membership.getUser().getId(), tenant.getId(),
                hash(rawRefreshToken), refreshExpiresAt));

        return new TokenResponse(accessToken.value(), accessToken.expiresAt(), rawRefreshToken, refreshExpiresAt,
                describe(membership, tenant));
    }

    private MeResponse describe(Membership membership, Tenant tenant) {
        return MeResponse.of(membership, tenant, accountDirectory.activeTenantsOf(membership.getUser().getId()));
    }

    private Tenant loadTenant(UUID tenantId) {
        return tenantRepository.findById(tenantId).orElseThrow(() -> new NotFoundException("Empresa"));
    }

    private static BusinessException invalidSession() {
        return new BusinessException("INVALID_REFRESH_TOKEN", "Sessão expirada. Faça login novamente.",
                HttpStatus.UNAUTHORIZED);
    }

    /** A mesma resposta para empresa inexistente e empresa de que a pessoa não faz parte. */
    private static BusinessException tenantUnavailable() {
        return new BusinessException("TENANT_UNAVAILABLE", "Você não tem acesso a esta empresa", HttpStatus.NOT_FOUND);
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
