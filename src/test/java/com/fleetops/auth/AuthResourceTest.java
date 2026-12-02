package com.fleetops.auth;

import com.fleetops.common.TestSupport;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class AuthResourceTest {

    @Inject
    TestSupport testSupport;

    @Test
    void firstUserInOrgBecomesAdministrator() {
        String orgSlug = testSupport.createOrganization("Auth Org");
        given().contentType(ContentType.JSON)
                .body(Map.of("organizationSlug", orgSlug, "email", "first@test.com",
                        "password", "Password123!", "fullName", "First User"))
                .when().post("/api/v1/auth/register")
                .then().statusCode(201)
                .body("user.role", equalTo("ADMINISTRATOR"))
                .body("accessToken", notNullValue())
                .body("refreshToken", notNullValue());
    }

    @Test
    void duplicateEmailInSameOrgIsRejected() {
        String orgSlug = testSupport.createOrganization("Dup Org");
        testSupport.registerAdmin(orgSlug, "dup@test.com");

        given().contentType(ContentType.JSON)
                .body(Map.of("organizationSlug", orgSlug, "email", "dup@test.com",
                        "password", "Password123!", "fullName", "Second User"))
                .when().post("/api/v1/auth/register")
                .then().statusCode(409)
                .body("code", equalTo("EMAIL_TAKEN"));
    }

    @Test
    void loginWithWrongPasswordIsUnauthorized() {
        String orgSlug = testSupport.createOrganization("Login Org");
        testSupport.registerAdmin(orgSlug, "admin@test.com");

        given().contentType(ContentType.JSON)
                .body(Map.of("organizationSlug", orgSlug, "email", "admin@test.com", "password", "WrongPassword!"))
                .when().post("/api/v1/auth/login")
                .then().statusCode(401);
    }

    @Test
    void refreshTokenRotatesAndOldTokenCannotBeReused() {
        String orgSlug = testSupport.createOrganization("Refresh Org");
        String adminToken = testSupport.registerAdmin(orgSlug, "admin2@test.com");

        // Full login to get a fresh refresh token pair (register already issued one; use login for clarity).
        Map<String, Object> loginBody = Map.of("organizationSlug", orgSlug, "email", "admin2@test.com", "password", "Password123!");
        String refreshToken = given().contentType(ContentType.JSON).body(loginBody)
                .when().post("/api/v1/auth/login")
                .then().statusCode(200).extract().path("refreshToken");

        // First use succeeds and rotates the token.
        given().contentType(ContentType.JSON).body(Map.of("refreshToken", refreshToken))
                .when().post("/api/v1/auth/refresh")
                .then().statusCode(200)
                .body("accessToken", notNullValue());

        // Reusing the same (now-revoked) refresh token must fail.
        given().contentType(ContentType.JSON).body(Map.of("refreshToken", refreshToken))
                .when().post("/api/v1/auth/refresh")
                .then().statusCode(401);
    }

    @Test
    void onlyAdministratorCanCreateUsers() {
        String orgSlug = testSupport.createOrganization("Perm Org");
        String adminToken = testSupport.registerAdmin(orgSlug, "admin3@test.com");
        String viewerToken = testSupport.createUserWithRole(adminToken, orgSlug, "viewer@test.com", "VIEWER");

        given().header("Authorization", "Bearer " + viewerToken).contentType(ContentType.JSON)
                .body(Map.of("email", "nope@test.com", "password", "Password123!", "fullName", "Nope", "role", "VIEWER"))
                .when().post("/api/v1/auth/users")
                .then().statusCode(403);
    }

    @Test
    void unauthenticatedRequestToProtectedEndpointIsRejected() {
        given().when().get("/api/v1/vehicles")
                .then().statusCode(401);
    }
}
