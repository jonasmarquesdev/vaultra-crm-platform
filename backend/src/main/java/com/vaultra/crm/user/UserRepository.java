package com.vaultra.crm.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Só encontra quem tem vínculo com a empresa da transação (RLS). Para saber quem faz parte da equipe, e com qual
 * perfil, use o {@link MembershipRepository}; para procurar em toda a plataforma, o {@link AccountDirectory}.
 */
public interface UserRepository extends JpaRepository<User, UUID> {
}
