package com.fleetops.vehicle;

import com.fleetops.common.TestSupport;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;

@QuarkusTest
class VehicleResourceTest {

    @Inject
    TestSupport testSupport;

    private Map<String, Object> vehiclePayload(String vin, String plate) {
        return Map.of(
                "vin", vin,
                "licensePlate", plate,
                "make", "Ford",
                "model", "Transit",
                "year", 2022,
                "vehicleType", "VAN"
        );
    }

    @Test
    void administratorCanCreateAndFetchVehicle() {
        String orgSlug = testSupport.createOrganization("Vehicle Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@vehicle.test");

        int id = given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(vehiclePayload("VIN0001", "PLT-001"))
                .when().post("/api/v1/vehicles")
                .then().statusCode(201)
                .body("status", equalTo("AVAILABLE"))
                .extract().path("id");

        given().header("Authorization", "Bearer " + token)
                .when().get("/api/v1/vehicles/" + id)
                .then().statusCode(200)
                .body("vin", equalTo("VIN0001"));
    }

    @Test
    void duplicateVinInSameOrgIsRejected() {
        String orgSlug = testSupport.createOrganization("Dup Vin Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@dupvin.test");

        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(vehiclePayload("DUPVIN", "PLT-A"))
                .when().post("/api/v1/vehicles")
                .then().statusCode(201);

        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(vehiclePayload("DUPVIN", "PLT-B"))
                .when().post("/api/v1/vehicles")
                .then().statusCode(409)
                .body("code", equalTo("DUPLICATE_VIN"));
    }

    @Test
    void viewerCannotCreateVehicle() {
        String orgSlug = testSupport.createOrganization("Viewer Org");
        String adminToken = testSupport.registerAdmin(orgSlug, "admin@viewer.test");
        String viewerToken = testSupport.createUserWithRole(adminToken, orgSlug, "viewer@viewer.test", "VIEWER");

        given().header("Authorization", "Bearer " + viewerToken).contentType(ContentType.JSON)
                .body(vehiclePayload("VIN999", "PLT-999"))
                .when().post("/api/v1/vehicles")
                .then().statusCode(403);
    }

    @Test
    void organizationDataIsIsolatedBetweenTenants() {
        String orgA = testSupport.createOrganization("Org A");
        String tokenA = testSupport.registerAdmin(orgA, "admin@orga.test");
        int vehicleIdInOrgA = given().header("Authorization", "Bearer " + tokenA).contentType(ContentType.JSON)
                .body(vehiclePayload("ORGAVIN", "ORGA-1"))
                .when().post("/api/v1/vehicles")
                .then().statusCode(201).extract().path("id");

        String orgB = testSupport.createOrganization("Org B");
        String tokenB = testSupport.registerAdmin(orgB, "admin@orgb.test");

        // Org B cannot see Org A's vehicle, even by guessing its id.
        given().header("Authorization", "Bearer " + tokenB)
                .when().get("/api/v1/vehicles/" + vehicleIdInOrgA)
                .then().statusCode(404);

        // Org B's own vehicle list must not include Org A's vehicle.
        given().header("Authorization", "Bearer " + tokenB)
                .when().get("/api/v1/vehicles")
                .then().statusCode(200)
                .body("totalElements", equalTo(0));

        // Org A can still see its own vehicle.
        given().header("Authorization", "Bearer " + tokenA)
                .when().get("/api/v1/vehicles/" + vehicleIdInOrgA)
                .then().statusCode(200);
    }

    @Test
    void searchAndPaginationWork() {
        String orgSlug = testSupport.createOrganization("Search Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@search.test");

        for (int i = 0; i < 3; i++) {
            given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                    .body(vehiclePayload("SEARCHVIN" + i, "SRCH-" + i))
                    .when().post("/api/v1/vehicles")
                    .then().statusCode(201);
        }

        given().header("Authorization", "Bearer " + token)
                .queryParam("q", "SRCH-1")
                .when().get("/api/v1/vehicles")
                .then().statusCode(200)
                .body("totalElements", equalTo(1));

        given().header("Authorization", "Bearer " + token)
                .queryParam("page", 0).queryParam("size", 2)
                .when().get("/api/v1/vehicles")
                .then().statusCode(200)
                .body("items.size()", equalTo(2))
                .body("totalElements", greaterThanOrEqualTo(3));
    }
}
