package com.vaultra.crm.integration.support;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.UUID;

/**
 * Sessão de um usuário nos testes (resultado de cadastro, login ou refresh).
 */
public record Session(String email, String accessToken, String refreshToken, UUID userId, UUID tenantId,
                      String role) {

    static Session from(JsonNode tokenResponse, String email) {
        JsonNode user = tokenResponse.path("user");
        return new Session(email,
                tokenResponse.path("accessToken").asText(),
                tokenResponse.path("refreshToken").asText(),
                UUID.fromString(user.path("id").asText()),
                UUID.fromString(user.path("tenant").path("id").asText()),
                user.path("role").asText());
    }
}
