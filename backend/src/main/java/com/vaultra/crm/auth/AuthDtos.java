package com.vaultra.crm.auth;

import com.vaultra.crm.tenant.SubscriptionStatus;
import com.vaultra.crm.tenant.Tenant;
import com.vaultra.crm.user.Role;
import com.vaultra.crm.user.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 160) String companyName,
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 72) String password
    ) {
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }

    public record TokenResponse(
            String accessToken,
            Instant accessTokenExpiresAt,
            String refreshToken,
            Instant refreshTokenExpiresAt,
            MeResponse user
    ) {
    }

    public record MeResponse(UUID id, String name, String email, Role role, TenantSummary tenant) {

        public static MeResponse of(User user, Tenant tenant) {
            return new MeResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(),
                    new TenantSummary(tenant.getId(), tenant.getName(), tenant.getSubscriptionStatus(),
                            tenant.getSeatLimit(), tenant.getTimezone()));
        }
    }

    public record TenantSummary(UUID id, String name, SubscriptionStatus subscriptionStatus, int seatLimit,
                                String timezone) {
    }
}
