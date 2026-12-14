package com.vaultra.crm.common.web;

import com.vaultra.crm.user.User;

import java.util.UUID;

/**
 * Referência resumida a um usuário dentro de outras respostas.
 */
public record UserRef(UUID id, String name) {

    public static UserRef of(User user) {
        return user == null ? null : new UserRef(user.getId(), user.getName());
    }
}
