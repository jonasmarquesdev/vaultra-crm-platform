package com.vaultra.crm.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class TeamDtos {

    private TeamDtos() {
    }

    /** Se o e-mail já tem conta na plataforma, nome e senha são ignorados: valem os da pessoa. */
    public record CreateMemberRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotNull Role role,
            @Size(max = Membership.JOB_TITLE_MAX) String jobTitle
    ) {
    }

    /** Campo ausente não muda. {@code jobTitle} vazio apaga o cargo. */
    public record UpdateMemberRequest(Role role, Boolean active,
                                      @Size(max = Membership.JOB_TITLE_MAX) String jobTitle) {
    }

    /** @param existingAccount a pessoa já tinha conta e entra com a senha de sempre, não com a informada */
    public record AddedMemberResponse(MemberResponse member, boolean existingAccount) {
    }

    /**
     * @param id          id da pessoa, o mesmo em todas as empresas
     * @param jobTitle    cargo nesta empresa, ou nulo
     * @param lastLoginAt última entrada nesta empresa
     * @param createdAt   quando entrou na equipe
     */
    public record MemberResponse(UUID id, String name, String email, Role role, String jobTitle,
                                 boolean active, Instant lastLoginAt, Instant createdAt) {

        public static MemberResponse of(Membership membership) {
            User user = membership.getUser();
            return new MemberResponse(user.getId(), user.getName(), user.getEmail(), membership.getRole(),
                    membership.getJobTitle(), membership.isActive(), membership.getLastLoginAt(),
                    membership.getCreatedAt());
        }
    }
}
