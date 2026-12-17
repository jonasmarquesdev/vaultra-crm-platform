package com.vaultra.crm.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("update RefreshToken t set t.revokedAt = :now where t.userId = :userId and t.revokedAt is null")
    int revokeAllForUser(UUID userId, Instant now);

    /** Limpeza de todas as empresas pela função SECURITY DEFINER da V5: a tarefa agendada não tem empresa (RLS). */
    @Query(value = "select app_purge_expired_refresh_tokens(:threshold)", nativeQuery = true)
    long purgeExpiredBefore(Instant threshold);
}
