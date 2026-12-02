package com.fleetops.trip;

import com.fleetops.common.TestSupport;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

@QuarkusTest
class TripLifecycleAndConflictTest {

    @Inject
    TestSupport testSupport;

    private int createVehicle(String token, String vin) {
        return given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(Map.of("vin", vin, "licensePlate", vin + "-PLT", "make", "Ford", "model", "Transit",
                        "year", 2022, "vehicleType", "VAN"))
                .when().post("/api/v1/vehicles")
                .then().statusCode(201).extract().path("id");
    }

    private int createDriver(String token, String license) {
        return given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(Map.of("fullName", "Driver " + license, "phone", "+1-555-0000",
                        "licenseNumber", license, "licenseExpiry", java.time.LocalDate.now().plusYears(1).toString()))
                .when().post("/api/v1/drivers")
                .then().statusCode(201).extract().path("id");
    }

    private Map<String, Object> tripPayload(int vehicleId, int driverId, Instant start, Instant end) {
        return Map.of(
                "vehicleId", vehicleId,
                "driverId", driverId,
                "origin", "Warehouse A",
                "destination", "Depot B",
                "plannedDistanceKm", 42.5,
                "scheduledStart", start.toString(),
                "scheduledEnd", end.toString()
        );
    }

    @Test
    void overlappingVehicleAssignmentIsRejected() {
        String orgSlug = testSupport.createOrganization("Trip Vehicle Conflict Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@tvc.test");
        int vehicleId = createVehicle(token, "TVC-VIN");
        int driver1 = createDriver(token, "TVC-LIC-1");
        int driver2 = createDriver(token, "TVC-LIC-2");

        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        Instant end = start.plus(2, ChronoUnit.HOURS);

        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(tripPayload(vehicleId, driver1, start, end))
                .when().post("/api/v1/trips")
                .then().statusCode(201);

        // Same vehicle, overlapping window, different driver -> conflict.
        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(tripPayload(vehicleId, driver2, start.plus(30, ChronoUnit.MINUTES), end.plus(30, ChronoUnit.MINUTES)))
                .when().post("/api/v1/trips")
                .then().statusCode(409)
                .body("code", equalTo("VEHICLE_SCHEDULE_CONFLICT"));
    }

    @Test
    void overlappingDriverAssignmentIsRejected() {
        String orgSlug = testSupport.createOrganization("Trip Driver Conflict Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@tdc.test");
        int vehicle1 = createVehicle(token, "TDC-VIN-1");
        int vehicle2 = createVehicle(token, "TDC-VIN-2");
        int driverId = createDriver(token, "TDC-LIC");

        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        Instant end = start.plus(2, ChronoUnit.HOURS);

        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(tripPayload(vehicle1, driverId, start, end))
                .when().post("/api/v1/trips")
                .then().statusCode(201);

        // Same driver, overlapping window, different vehicle -> conflict.
        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(tripPayload(vehicle2, driverId, start.plus(30, ChronoUnit.MINUTES), end.plus(30, ChronoUnit.MINUTES)))
                .when().post("/api/v1/trips")
                .then().statusCode(409)
                .body("code", equalTo("DRIVER_SCHEDULE_CONFLICT"));
    }

    @Test
    void nonOverlappingTripsOnSameVehicleAreAllowed() {
        String orgSlug = testSupport.createOrganization("No Conflict Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@nc.test");
        int vehicleId = createVehicle(token, "NC-VIN");
        int driver1 = createDriver(token, "NC-LIC-1");
        int driver2 = createDriver(token, "NC-LIC-2");

        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        Instant end = start.plus(1, ChronoUnit.HOURS);

        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(tripPayload(vehicleId, driver1, start, end))
                .when().post("/api/v1/trips")
                .then().statusCode(201);

        // Starts exactly when the first one ends -> no overlap.
        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(tripPayload(vehicleId, driver2, end, end.plus(1, ChronoUnit.HOURS)))
                .when().post("/api/v1/trips")
                .then().statusCode(201);
    }

    @Test
    void fullLifecycleScheduledToActiveToCompletedUpdatesOdometer() {
        String orgSlug = testSupport.createOrganization("Lifecycle Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@lc.test");
        int vehicleId = createVehicle(token, "LC-VIN");
        int driverId = createDriver(token, "LC-LIC");

        Instant start = Instant.now().plus(1, ChronoUnit.HOURS);
        Instant end = start.plus(2, ChronoUnit.HOURS);

        int tripId = given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(tripPayload(vehicleId, driverId, start, end))
                .when().post("/api/v1/trips")
                .then().statusCode(201).body("status", equalTo("SCHEDULED")).extract().path("id");

        given().header("Authorization", "Bearer " + token)
                .when().post("/api/v1/trips/" + tripId + "/start")
                .then().statusCode(200).body("status", equalTo("ACTIVE"));

        given().header("Authorization", "Bearer " + token)
                .when().get("/api/v1/vehicles/" + vehicleId)
                .then().statusCode(200).body("status", equalTo("ASSIGNED"));

        given().header("Authorization", "Bearer " + token)
                .queryParam("actualDistanceKm", 50.0)
                .when().post("/api/v1/trips/" + tripId + "/complete")
                .then().statusCode(200)
                .body("status", equalTo("COMPLETED"))
                .body("actualDistanceKm", equalTo(50.0f));

        given().header("Authorization", "Bearer " + token)
                .when().get("/api/v1/vehicles/" + vehicleId)
                .then().statusCode(200)
                .body("status", equalTo("AVAILABLE"))
                .body("odometerKm", equalTo(50.0f));
    }

    @Test
    void cancellingAScheduledTripReleasesNoHold() {
        String orgSlug = testSupport.createOrganization("Cancel Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@cancel.test");
        int vehicleId = createVehicle(token, "CNL-VIN");
        int driverId = createDriver(token, "CNL-LIC");

        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        Instant end = start.plus(1, ChronoUnit.HOURS);

        int tripId = given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(tripPayload(vehicleId, driverId, start, end))
                .when().post("/api/v1/trips")
                .then().statusCode(201).extract().path("id");

        given().header("Authorization", "Bearer " + token)
                .queryParam("reason", "Customer cancelled")
                .when().post("/api/v1/trips/" + tripId + "/cancel")
                .then().statusCode(200).body("status", equalTo("CANCELLED"));

        // A new trip in the exact same window is now allowed since the cancelled one no longer blocks.
        int driver2 = createDriver(token, "CNL-LIC-2");
        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(tripPayload(vehicleId, driver2, start, end))
                .when().post("/api/v1/trips")
                .then().statusCode(201);
    }

    @Test
    void vehicleInMaintenanceCannotBeScheduledForATrip() {
        String orgSlug = testSupport.createOrganization("Maint Block Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@mb.test");
        int vehicleId = createVehicle(token, "MB-VIN");
        int driverId = createDriver(token, "MB-LIC");

        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(Map.of("vehicleId", vehicleId, "maintenanceType", "OIL_CHANGE", "scheduledDate", java.time.LocalDate.now().toString()))
                .when().post("/api/v1/maintenance")
                .then().statusCode(201);

        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(tripPayload(vehicleId, driverId, start, start.plus(1, ChronoUnit.HOURS)))
                .when().post("/api/v1/trips")
                .then().statusCode(409)
                .body("code", equalTo("VEHICLE_UNAVAILABLE"));
    }
}
