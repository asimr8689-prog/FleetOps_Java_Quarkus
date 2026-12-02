package com.fleetops.common;

import com.fleetops.organization.Organization;
import com.fleetops.organization.OrganizationRepository;
import io.restassured.http.ContentType;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;

/**
 * Shared test fixtures: creates an organization directly (bypassing HTTP,
 * since org provisioning is out of scope for this API - orgs are seeded by
 * an operator), then registers/logs in users over real HTTP to get real
 * access tokens exercising the full auth flow.
 */
@ApplicationScoped
public class TestSupport {

    @Inject
    OrganizationRepository organizationRepository;

    @Transactional
    public String createOrganization(String namePrefix) {
        Organization org = new Organization();
        org.name = namePrefix + " " + UUID.randomUUID();
        org.slug = (namePrefix + "-" + UUID.randomUUID()).toLowerCase().replace(" ", "-");
        organizationRepository.persist(org);
        return org.slug;
    }

    /** Registers the first user of an org (becomes ADMINISTRATOR) and returns their access token. */
    public String registerAdmin(String orgSlug, String email) {
        Map<String, Object> body = Map.of(
                "organizationSlug", orgSlug,
                "email", email,
                "password", "Password123!",
                "fullName", "Test Admin"
        );
        return given().contentType(ContentType.JSON).body(body)
                .when().post("/api/v1/auth/register")
                .then().statusCode(201)
                .extract().path("accessToken");
    }

    /** Uses an admin's token to provision another user with a specific role, returns that user's token. */
    public String createUserWithRole(String adminToken, String orgSlug, String email, String role) {
        Map<String, Object> createBody = Map.of(
                "email", email,
                "password", "Password123!",
                "fullName", "Test " + role,
                "role", role
        );
        given().header("Authorization", "Bearer " + adminToken).contentType(ContentType.JSON).body(createBody)
                .when().post("/api/v1/auth/users")
                .then().statusCode(201);

        Map<String, Object> loginBody = Map.of(
                "organizationSlug", orgSlug,
                "email", email,
                "password", "Password123!"
        );
        return given().contentType(ContentType.JSON).body(loginBody)
                .when().post("/api/v1/auth/login")
                .then().statusCode(200)
                .extract().path("accessToken");
    }
}
