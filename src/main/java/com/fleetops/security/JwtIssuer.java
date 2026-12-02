package com.fleetops.security;

import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.time.Duration;

/** Issues signed access tokens for authenticated users using SmallRye JWT Build. */
@ApplicationScoped
public class JwtIssuer {

    @ConfigProperty(name = "fleetops.jwt.access-token-minutes", defaultValue = "30")
    long accessTokenMinutes;

    @ConfigProperty(name = "mp.jwt.verify.issuer")
    String issuer;

    public String issueAccessToken(Long userId, Long organizationId, Role role, String email) {
        return Jwt.issuer(issuer)
                .subject(String.valueOf(userId))
                .claim("orgId", organizationId)
                .claim("role", role.name())
                .claim("email", email)
                .groups(role.name())
                .expiresIn(Duration.ofMinutes(accessTokenMinutes))
                .sign();
    }
}
