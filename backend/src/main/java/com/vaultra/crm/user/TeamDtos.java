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

    public record CreateMemberRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotNull Role role
    ) {
    }

    public record UpdateMemberRequest(@Size(max = 120) String name, Role role, Boolean active) {
    }

    public record MemberResponse(UUID id, String name, String email, Role role, boolean active,
                                 Instant lastLoginAt, Instant createdAt) {

        public static MemberResponse of(User user) {
            return new MemberResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(),
                    user.isActive(), user.getLastLoginAt(), user.getCreatedAt());
        }
    }
}
