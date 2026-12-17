package com.vaultra.crm.user;

import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.security.TenantLookup;
import com.vaultra.crm.tenant.Tenant;
import com.vaultra.crm.tenant.TenantRepository;
import com.vaultra.crm.user.TeamDtos.CreateMemberRequest;
import com.vaultra.crm.user.TeamDtos.MemberResponse;
import com.vaultra.crm.user.TeamDtos.UpdateMemberRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class TeamService {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;
    private final TenantLookup tenantLookup;

    public TeamService(UserRepository userRepository, TenantRepository tenantRepository,
                       PasswordEncoder passwordEncoder, TenantLookup tenantLookup) {
        this.userRepository = userRepository;
        this.tenantRepository = tenantRepository;
        this.passwordEncoder = passwordEncoder;
        this.tenantLookup = tenantLookup;
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> list(AuthenticatedUser actor) {
        return userRepository.findAllByTenantIdOrderByNameAsc(actor.tenantId()).stream()
                .map(MemberResponse::of)
                .toList();
    }

    @Transactional
    public MemberResponse create(AuthenticatedUser actor, CreateMemberRequest request) {
        String email = request.email().trim().toLowerCase();
        // O e-mail é único na plataforma: a checagem precisa enxergar todas as empresas, não só a do admin (RLS).
        if (tenantLookup.byUserEmail(email).isPresent()) {
            throw new BusinessException("EMAIL_IN_USE", "Já existe uma conta com este e-mail", HttpStatus.CONFLICT);
        }
        ensureSeatAvailable(actor.tenantId());
        User user = userRepository.save(new User(actor.tenantId(), request.name().trim(), email,
                passwordEncoder.encode(request.password()), request.role()));
        return MemberResponse.of(user);
    }

    @Transactional
    public MemberResponse update(AuthenticatedUser actor, UUID memberId, UpdateMemberRequest request) {
        User user = userRepository.findByIdAndTenantId(memberId, actor.tenantId())
                .orElseThrow(() -> new NotFoundException("Usuário"));
        boolean isSelf = user.getId().equals(actor.userId());

        if (request.name() != null && !request.name().isBlank()) {
            user.setName(request.name().trim());
        }
        if (request.role() != null && request.role() != user.getRole()) {
            if (isSelf) {
                throw new BusinessException("CANNOT_CHANGE_OWN_ROLE", "Você não pode alterar o próprio perfil");
            }
            user.setRole(request.role());
        }
        if (request.active() != null && request.active() != user.isActive()) {
            if (isSelf) {
                throw new BusinessException("CANNOT_DEACTIVATE_SELF", "Você não pode desativar a própria conta");
            }
            if (request.active()) {
                ensureSeatAvailable(actor.tenantId());
            }
            user.setActive(request.active());
        }
        return MemberResponse.of(user);
    }

    /** Cada usuário ativo ocupa um assento; o limite vem da quantidade contratada no Stripe. */
    private void ensureSeatAvailable(UUID tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId).orElseThrow(() -> new NotFoundException("Empresa"));
        long activeUsers = userRepository.countByTenantIdAndActiveTrue(tenantId);
        if (activeUsers >= tenant.getSeatLimit()) {
            throw new BusinessException("SEAT_LIMIT_REACHED",
                    "Limite de " + tenant.getSeatLimit() + " usuários do plano atingido. Aumente os assentos na assinatura.");
        }
    }
}
