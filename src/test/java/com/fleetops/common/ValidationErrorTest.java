package com.fleetops.common;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class ValidationErrorTest {

    @Inject
    TestSupport testSupport;

    @Test
    void missingRequiredFieldsOnRegisterReturns400WithDetails() {
        given().contentType(ContentType.JSON)
                .body(Map.of("organizationSlug", "", "email", "not-an-email", "password", "short", "fullName", ""))
                .when().post("/api/v1/auth/register")
                .then().statusCode(400)
                .body("code", equalTo("VALIDATION_ERROR"))
                .body("details", notNullValue());
    }

    @Test
    void vehicleWithMissingFieldsIsRejectedWithValidationError() {
        String orgSlug = testSupport.createOrganization("Validation Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@valid.test");

        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(Map.of("vin", "", "licensePlate", "", "make", "", "model", "", "year", 1800, "vehicleType", ""))
                .when().post("/api/v1/vehicles")
                .then().statusCode(400)
                .body("code", equalTo("VALIDATION_ERROR"));
    }

    @Test
    void notFoundResourceReturnsConsistentErrorEnvelope() {
        String orgSlug = testSupport.createOrganization("NotFound Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@nf.test");

        given().header("Authorization", "Bearer " + token)
                .when().get("/api/v1/vehicles/999999")
                .then().statusCode(404)
                .body("code", equalTo("NOT_FOUND"));
    }
}
