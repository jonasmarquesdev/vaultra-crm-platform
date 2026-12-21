package com.vaultra.crm.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /** Em todas as empresas da pessoa, e não só na da transação: daí a função SECURITY DEFINER da V8. */
    @Query(value = "select app_revoke_refresh_tokens_of_user(:userId, :now)", nativeQuery = true)
    long revokeAllForUser(UUID userId, Instant now);

    /** Limpeza de todas as empresas pela função SECURITY DEFINER da V5: a tarefa agendada não tem empresa (RLS). */
    @Query(value = "select app_purge_expired_refresh_tokens(:threshold)", nativeQuery = true)
    long purgeExpiredBefore(Instant threshold);
}
