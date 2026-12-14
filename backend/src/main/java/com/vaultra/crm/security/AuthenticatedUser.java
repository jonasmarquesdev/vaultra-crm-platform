package com.vaultra.crm.security;

import com.vaultra.crm.user.Role;

import java.util.UUID;

/**
 * Usuário da requisição atual, extraído do JWT. Os controllers o recebem como parâmetro e o repassam aos
 * serviços, que usam {@link #tenantId()} em todas as consultas: é isso que garante o isolamento entre empresas.
 */
public record AuthenticatedUser(UUID userId, UUID tenantId, Role role) {

    public boolean isAdmin() {
        return role == Role.ADMIN_EMPRESA;
    }
}
