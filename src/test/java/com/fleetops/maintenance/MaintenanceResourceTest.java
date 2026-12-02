package com.fleetops.maintenance;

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
class MaintenanceResourceTest {

    @Inject
    TestSupport testSupport;

    private int createVehicle(String token, String vin) {
        return given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(Map.of("vin", vin, "licensePlate", vin + "-PLT", "make", "Ford", "model", "Transit",
                        "year", 2022, "vehicleType", "VAN"))
                .when().post("/api/v1/vehicles")
                .then().statusCode(201).extract().path("id");
    }

    @Test
    void schedulingMaintenanceForTodayTakesVehicleOutOfService() {
        String orgSlug = testSupport.createOrganization("Maint Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@maint.test");
        int vehicleId = createVehicle(token, "MNT-VIN-1");

        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(Map.of("vehicleId", vehicleId, "maintenanceType", "OIL_CHANGE", "scheduledDate", LocalDate.now().toString()))
                .when().post("/api/v1/maintenance")
                .then().statusCode(201)
                .body("status", equalTo("SCHEDULED"));

        given().header("Authorization", "Bearer " + token)
                .when().get("/api/v1/vehicles/" + vehicleId)
                .then().statusCode(200)
                .body("status", equalTo("IN_MAINTENANCE"));
    }

    @Test
    void completingMaintenanceReturnsVehicleToAvailableAndUpdatesOdometer() {
        String orgSlug = testSupport.createOrganization("Maint Complete Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@mc.test");
        int vehicleId = createVehicle(token, "MNT-VIN-2");

        int recordId = given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(Map.of("vehicleId", vehicleId, "maintenanceType", "TIRE_ROTATION", "scheduledDate", LocalDate.now().toString()))
                .when().post("/api/v1/maintenance")
                .then().statusCode(201).extract().path("id");

        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(Map.of("odometerAtService", 12345.5, "cost", 85.00,
                        "nextDueOdometer", 17345.5, "nextDueDate", LocalDate.now().plusDays(90).toString()))
                .when().post("/api/v1/maintenance/" + recordId + "/complete")
                .then().statusCode(200)
                .body("status", equalTo("COMPLETED"));

        given().header("Authorization", "Bearer " + token)
                .when().get("/api/v1/vehicles/" + vehicleId)
                .then().statusCode(200)
                .body("status", equalTo("AVAILABLE"))
                .body("odometerKm", equalTo(12345.5f));
    }

    @Test
    void completingAlreadyCompletedRecordIsRejected() {
        String orgSlug = testSupport.createOrganization("Maint Double Complete Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@mdc.test");
        int vehicleId = createVehicle(token, "MNT-VIN-3");

        int recordId = given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(Map.of("vehicleId", vehicleId, "maintenanceType", "BRAKE_SERVICE", "scheduledDate", LocalDate.now().toString()))
                .when().post("/api/v1/maintenance")
                .then().statusCode(201).extract().path("id");

        Map<String, Object> completion = Map.of("odometerAtService", 100.0, "cost", 50.0);
        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON).body(completion)
                .when().post("/api/v1/maintenance/" + recordId + "/complete")
                .then().statusCode(200);

        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON).body(completion)
                .when().post("/api/v1/maintenance/" + recordId + "/complete")
                .then().statusCode(409)
                .body("code", equalTo("INVALID_TRANSITION"));
    }
}
