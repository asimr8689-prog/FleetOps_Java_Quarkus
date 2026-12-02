package com.fleetops.driver;

import com.fleetops.common.TestSupport;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

@QuarkusTest
class DriverResourceTest {

    @Inject
    TestSupport testSupport;

    private Map<String, Object> driverPayload(String license) {
        return Map.of(
                "fullName", "Jane Driver",
                "phone", "+1-555-0000",
                "email", "jane@test.com",
                "licenseNumber", license,
                "licenseExpiry", LocalDate.now().plusYears(1).toString()
        );
    }

    @Test
    void createAndFetchDriver() {
        String orgSlug = testSupport.createOrganization("Driver Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@driver.test");

        int id = given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(driverPayload("LIC-001"))
                .when().post("/api/v1/drivers")
                .then().statusCode(201)
                .body("availability", equalTo("AVAILABLE"))
                .extract().path("id");

        given().header("Authorization", "Bearer " + token)
                .when().get("/api/v1/drivers/" + id)
                .then().statusCode(200)
                .body("licenseNumber", equalTo("LIC-001"));
    }

    @Test
    void duplicateLicenseNumberIsRejected() {
        String orgSlug = testSupport.createOrganization("Dup License Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@dup.test");

        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(driverPayload("DUPLIC"))
                .when().post("/api/v1/drivers")
                .then().statusCode(201);

        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(driverPayload("DUPLIC"))
                .when().post("/api/v1/drivers")
                .then().statusCode(409)
                .body("code", equalTo("DUPLICATE_LICENSE"));
    }

    @Test
    void dispatcherCanChangeAvailabilityButNotCreateDriver() {
        String orgSlug = testSupport.createOrganization("Dispatcher Org");
        String adminToken = testSupport.registerAdmin(orgSlug, "admin@dispatch.test");
        String dispatcherToken = testSupport.createUserWithRole(adminToken, orgSlug, "dispatch@dispatch.test", "DISPATCHER");

        int id = given().header("Authorization", "Bearer " + adminToken).contentType(ContentType.JSON)
                .body(driverPayload("DISP-001"))
                .when().post("/api/v1/drivers")
                .then().statusCode(201).extract().path("id");

        given().header("Authorization", "Bearer " + dispatcherToken).contentType(ContentType.JSON)
                .body(driverPayload("DISP-002"))
                .when().post("/api/v1/drivers")
                .then().statusCode(403);

        given().header("Authorization", "Bearer " + dispatcherToken)
                .queryParam("availability", "OFF_DUTY")
                .when().patch("/api/v1/drivers/" + id + "/availability")
                .then().statusCode(200)
                .body("availability", equalTo("OFF_DUTY"));
    }
}
