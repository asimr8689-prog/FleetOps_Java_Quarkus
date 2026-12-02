package com.fleetops.reporting;

import com.fleetops.common.TestSupport;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

@QuarkusTest
class ReportResourceTest {

    @Inject
    TestSupport testSupport;

    @Test
    void fleetUtilizationReflectsAssignedVehicles() {
        String orgSlug = testSupport.createOrganization("Report Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@report.test");

        int vehicleId = given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(Map.of("vin", "REP-VIN", "licensePlate", "REP-PLT", "make", "Ford", "model", "Transit",
                        "year", 2022, "vehicleType", "VAN"))
                .when().post("/api/v1/vehicles")
                .then().statusCode(201).extract().path("id");

        given().header("Authorization", "Bearer " + token)
                .when().get("/api/v1/reports/fleet-utilization")
                .then().statusCode(200)
                .body("totalVehicles", equalTo(1));

        given().header("Authorization", "Bearer " + token)
                .queryParam("status", "ASSIGNED")
                .when().patch("/api/v1/vehicles/" + vehicleId + "/status")
                .then().statusCode(200);

        given().header("Authorization", "Bearer " + token)
                .when().get("/api/v1/reports/fleet-utilization")
                .then().statusCode(200)
                .body("utilizationRate", equalTo(1.0f));
    }

    @Test
    void vehicleOperatingCostsCsvIsDownloadable() {
        String orgSlug = testSupport.createOrganization("CSV Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@csv.test");

        given().header("Authorization", "Bearer " + token)
                .when().get("/api/v1/reports/vehicle-operating-costs/csv")
                .then().statusCode(200)
                .header("Content-Disposition", org.hamcrest.Matchers.containsString("attachment"));
    }
}
