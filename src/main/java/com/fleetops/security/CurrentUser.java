package com.fleetops.security;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.jwt.JsonWebToken;

/**
 * Request-scoped accessor for the authenticated caller's identity, read out of
 * the verified JWT. This is what enforces organization-level data isolation:
 * every repository/service call reads {@link #organizationId()} from here
 * rather than trusting a value supplied by the client.
 */
@RequestScoped
public class CurrentUser {

    @Inject
    JsonWebToken jwt;

    public boolean isAuthenticated() {
        return jwt != null && jwt.getSubject() != null;
    }

    public Long userId() {
        requireAuthenticated();
        return Long.valueOf(jwt.getSubject());
    }

    public Long organizationId() {
        requireAuthenticated();
        Object claim = jwt.getClaim("orgId");
        if (claim == null) {
            throw new IllegalStateException("JWT is missing required orgId claim");
        }
        return Long.valueOf(claim.toString());
    }

    public Role role() {
        requireAuthenticated();
        String role = jwt.getClaim("role");
        return Role.valueOf(role);
    }

    public String email() {
        requireAuthenticated();
        return jwt.getClaim("email");
    }

    public boolean hasAnyRole(Role... roles) {
        Role current = role();
        for (Role r : roles) {
            if (r == current) {
                return true;
            }
        }
        return false;
    }

    private void requireAuthenticated() {
        if (!isAuthenticated()) {
            throw new IllegalStateException("No authenticated user in this request context");
        }
    }
}
