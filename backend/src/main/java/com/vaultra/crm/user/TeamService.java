package com.vaultra.crm.user;

import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.common.exception.NotFoundException;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.tenant.Tenant;
import com.vaultra.crm.tenant.TenantRepository;
import com.vaultra.crm.user.TeamDtos.AddedMemberResponse;
import com.vaultra.crm.user.TeamDtos.CreateMemberRequest;
import com.vaultra.crm.user.TeamDtos.MemberResponse;
import com.vaultra.crm.user.TeamDtos.UpdateMemberRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class TeamService {

    private final UserRepository userRepository;
    private final MembershipRepository membershipRepository;
    private final AccountDirectory accountDirectory;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;

    public TeamService(UserRepository userRepository, MembershipRepository membershipRepository,
                       AccountDirectory accountDirectory, TenantRepository tenantRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.accountDirectory = accountDirectory;
        this.tenantRepository = tenantRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> list(AuthenticatedUser actor) {
        return membershipRepository.findAllByTenantIdOrderByUserNameAsc(actor.tenantId()).stream()
                .map(MemberResponse::of)
                .toList();
    }

    /** Quem já tem conta na plataforma, por estar em outra empresa, ganha só o vínculo e mantém nome e senha. */
    @Transactional
    public AddedMemberResponse create(AuthenticatedUser actor, CreateMemberRequest request) {
        String email = request.email().trim().toLowerCase();
        Optional<UUID> existingId = accountDirectory.findUserIdByEmail(email);
        if (existingId.isPresent()
                && membershipRepository.existsByTenantIdAndUserId(actor.tenantId(), existingId.get())) {
            throw new BusinessException("ALREADY_MEMBER",
                    "Esta pessoa já está na equipe. Se estiver inativa, reative-a na lista.", HttpStatus.CONFLICT);
        }
        ensureSeatAvailable(actor.tenantId());
        User user = existingId.map(userRepository::getReferenceById)
                .orElseGet(() -> userRepository.save(new User(request.name().trim(), email,
                        passwordEncoder.encode(request.password()))));
        Membership membership = new Membership(actor.tenantId(), user, request.role());
        membership.setJobTitle(request.jobTitle());
        // O flush vem antes da resposta: só com o vínculo gravado o RLS deixa ler o nome de quem já tinha conta.
        membershipRepository.saveAndFlush(membership);
        return new AddedMemberResponse(MemberResponse.of(membership), existingId.isPresent());
    }

    @Transactional
    public MemberResponse update(AuthenticatedUser actor, UUID memberId, UpdateMemberRequest request) {
        Membership membership = membershipRepository.findByTenantIdAndUserId(actor.tenantId(), memberId)
                .orElseThrow(() -> new NotFoundException("Usuário"));
        boolean isSelf = memberId.equals(actor.userId());

        if (request.role() != null && request.role() != membership.getRole()) {
            if (isSelf) {
                throw new BusinessException("CANNOT_CHANGE_OWN_ROLE", "Você não pode alterar o próprio perfil");
            }
            membership.setRole(request.role());
        }
        if (request.active() != null && request.active() != membership.isActive()) {
            if (isSelf) {
                throw new BusinessException("CANNOT_DEACTIVATE_SELF", "Você não pode desativar a própria conta");
            }
            if (request.active()) {
                ensureSeatAvailable(actor.tenantId());
            }
            membership.setActive(request.active());
        }
        if (request.jobTitle() != null) {
            membership.setJobTitle(request.jobTitle());
        }
        return MemberResponse.of(membership);
    }

    /** Cada vínculo ativo ocupa um assento; o limite vem da quantidade contratada no Stripe. */
    private void ensureSeatAvailable(UUID tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId).orElseThrow(() -> new NotFoundException("Empresa"));
        long activeMembers = membershipRepository.countByTenantIdAndActiveTrue(tenantId);
        if (activeMembers >= tenant.getSeatLimit()) {
            throw new BusinessException("SEAT_LIMIT_REACHED",
                    "Limite de " + tenant.getSeatLimit() + " usuários do plano atingido. Aumente os assentos na assinatura.");
        }
    }
}
