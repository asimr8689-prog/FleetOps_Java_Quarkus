package com.fleetops.auth;

import com.fleetops.audit.AuditService;
import com.fleetops.auth.dto.AuthResponse;
import com.fleetops.auth.dto.CreateUserRequest;
import com.fleetops.auth.dto.LoginRequest;
import com.fleetops.auth.dto.RegisterRequest;
import com.fleetops.auth.dto.UserSummary;
import com.fleetops.common.ApiException;
import com.fleetops.organization.Organization;
import com.fleetops.organization.OrganizationRepository;
import com.fleetops.security.CurrentUser;
import com.fleetops.security.JwtIssuer;
import com.fleetops.security.PasswordService;
import com.fleetops.security.Role;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.UUID;

@ApplicationScoped
public class AuthService {

    @Inject
    UserRepository userRepository;

    @Inject
    RefreshTokenRepository refreshTokenRepository;

    @Inject
    OrganizationRepository organizationRepository;

    @Inject
    PasswordService passwordService;

    @Inject
    JwtIssuer jwtIssuer;

    @Inject
    AuditService auditService;

    @Inject
    CurrentUser currentUser;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        Organization org = organizationRepository.findBySlug(request.organizationSlug())
                .orElseThrow(() -> ApiException.badRequest("Unknown organization: " + request.organizationSlug()));

        userRepository.findByOrgAndEmail(org.id, request.email()).ifPresent(u -> {
            throw ApiException.conflict("EMAIL_TAKEN", "A user with this email already exists in this organization");
        });

        boolean isFirstUser = userRepository.count("organizationId", org.id) == 0;
        Role role = isFirstUser ? Role.ADMINISTRATOR : Role.VIEWER;

        User user = new User();
        user.organizationId = org.id;
        user.email = request.email();
        user.passwordHash = passwordService.hash(request.password());
        user.fullName = request.fullName();
        user.role = role;
        userRepository.persist(user);

        auditService.record(org.id, user.id, "USER_REGISTERED", "User", user.id, "Self-registered as " + role);

        return issueTokens(user);
    }

    @Transactional
    public UserSummary createUser(CreateUserRequest request) {
        if (currentUser.role() != Role.ADMINISTRATOR) {
            throw ApiException.forbidden("Only administrators may create users");
        }
        Long orgId = currentUser.organizationId();
        userRepository.findByOrgAndEmail(orgId, request.email()).ifPresent(u -> {
            throw ApiException.conflict("EMAIL_TAKEN", "A user with this email already exists in this organization");
        });

        User user = new User();
        user.organizationId = orgId;
        user.email = request.email();
        user.passwordHash = passwordService.hash(request.password());
        user.fullName = request.fullName();
        user.role = request.role();
        userRepository.persist(user);

        auditService.record(orgId, currentUser.userId(), "USER_CREATED", "User", user.id,
                "Created with role " + request.role());
        return UserSummary.from(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        Organization org = organizationRepository.findBySlug(request.organizationSlug())
                .orElseThrow(() -> ApiException.unauthorized("Invalid credentials"));

        User user = userRepository.findByOrgAndEmail(org.id, request.email())
                .orElseThrow(() -> ApiException.unauthorized("Invalid credentials"));

        if (!user.active || !passwordService.matches(request.password(), user.passwordHash)) {
            throw ApiException.unauthorized("Invalid credentials");
        }

        auditService.record(org.id, user.id, "USER_LOGIN", "User", user.id, null);
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refresh(String rawRefreshToken) {
        String hash = sha256(rawRefreshToken);
        RefreshToken token = refreshTokenRepository.findByHash(hash)
                .orElseThrow(() -> ApiException.unauthorized("Invalid refresh token"));

        if (!token.isValid()) {
            throw ApiException.unauthorized("Refresh token expired or revoked");
        }
        User user = userRepository.findByIdOptional(token.userId)
                .orElseThrow(() -> ApiException.unauthorized("Invalid refresh token"));

        token.revoked = true; // rotate on use
        return issueTokens(user);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        String hash = sha256(rawRefreshToken);
        refreshTokenRepository.findByHash(hash).ifPresent(t -> t.revoked = true);
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtIssuer.issueAccessToken(user.id, user.organizationId, user.role, user.email);

        String rawRefreshToken = UUID.randomUUID() + "." + UUID.randomUUID();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.userId = user.id;
        refreshToken.tokenHash = sha256(rawRefreshToken);
        refreshToken.expiresAt = Instant.now().plus(14, ChronoUnit.DAYS);
        refreshTokenRepository.persist(refreshToken);

        return new AuthResponse(accessToken, rawRefreshToken, UserSummary.from(user));
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest.digest(value.getBytes()));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
