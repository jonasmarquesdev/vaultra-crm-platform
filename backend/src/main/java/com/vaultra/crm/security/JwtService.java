package com.vaultra.crm.security;

import com.vaultra.crm.config.AppProperties;
import com.vaultra.crm.user.Membership;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Emite access tokens curtos (HS256). O refresh token é opaco e fica no banco (ver {@code auth.RefreshToken}).
 */
@Service
public class JwtService {

    private final JwtEncoder encoder;
    private final AppProperties.Jwt properties;

    public JwtService(JwtEncoder encoder, AppProperties properties) {
        this.encoder = encoder;
        this.properties = properties.jwt();
    }

    /** O token vale para uma empresa: a do vínculo, com o perfil que a pessoa tem nela. */
    public IssuedAccessToken issue(Membership membership) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(properties.accessTokenTtl());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .subject(membership.getUser().getId().toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(JwtClaims.TENANT_ID, membership.getTenantId().toString())
                .claim(JwtClaims.ROLE, membership.getRole().name())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedAccessToken(token, expiresAt);
    }

    public record IssuedAccessToken(String value, Instant expiresAt) {
    }
}
