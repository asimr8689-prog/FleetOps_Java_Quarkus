package com.fleetops.security;

import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

import java.lang.reflect.Method;

/**
 * Enforces {@link RequireRole} on any resource method/class that carries it.
 * Runs after authentication (higher priority number = later), so the JWT is
 * already verified and {@link CurrentUser} is populated by the time this runs.
 */
@Provider
@Priority(Priorities.AUTHORIZATION)
public class RoleAuthorizationFilter implements ContainerRequestFilter {

    @Inject
    ResourceInfo resourceInfo;

    @Inject
    CurrentUser currentUser;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        Method method = resourceInfo.getResourceMethod();
        RequireRole annotation = method.getAnnotation(RequireRole.class);
        if (annotation == null) {
            annotation = resourceInfo.getResourceClass().getAnnotation(RequireRole.class);
        }
        if (annotation == null || annotation.value().length == 0) {
            return; // no role restriction declared
        }
        if (!currentUser.isAuthenticated()) {
            requestContext.abortWith(Response.status(Response.Status.UNAUTHORIZED).build());
            return;
        }
        Role actual = currentUser.role();
        for (Role allowed : annotation.value()) {
            if (allowed == actual) {
                return;
            }
        }
        requestContext.abortWith(Response.status(Response.Status.FORBIDDEN)
                .entity("Role " + actual + " is not permitted to perform this action")
                .build());
    }
}
