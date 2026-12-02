package com.fleetops.auth;

import com.fleetops.auth.dto.AuthResponse;
import com.fleetops.auth.dto.CreateUserRequest;
import com.fleetops.auth.dto.LoginRequest;
import com.fleetops.auth.dto.RefreshRequest;
import com.fleetops.auth.dto.RegisterRequest;
import com.fleetops.auth.dto.UserSummary;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/api/v1/auth")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Authentication", description = "Registration, login, token refresh and user provisioning")
public class AuthResource {

    @Inject
    AuthService authService;

    @POST
    @Path("/register")
    @Operation(summary = "Register a new user. The first user in an organization becomes an administrator.")
    public Response register(@Valid RegisterRequest request) {
        return Response.status(Response.Status.CREATED).entity(authService.register(request)).build();
    }

    @POST
    @Path("/login")
    @Operation(summary = "Authenticate and receive an access + refresh token pair")
    public AuthResponse login(@Valid LoginRequest request) {
        return authService.login(request);
    }

    @POST
    @Path("/refresh")
    @Operation(summary = "Exchange a valid refresh token for a new token pair")
    public AuthResponse refresh(@Valid RefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    @POST
    @Path("/logout")
    @Operation(summary = "Revoke a refresh token")
    public Response logout(@Valid RefreshRequest request) {
        authService.logout(request.refreshToken());
        return Response.noContent().build();
    }

    @POST
    @Path("/users")
    @Operation(summary = "Administrator-only: provision a new user with a specific role")
    public Response createUser(@Valid CreateUserRequest request) {
        UserSummary summary = authService.createUser(request);
        return Response.status(Response.Status.CREATED).entity(summary).build();
    }
}
