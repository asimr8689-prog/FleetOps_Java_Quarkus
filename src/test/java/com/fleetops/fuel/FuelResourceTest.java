package com.fleetops.fuel;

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
class FuelResourceTest {

    @Inject
    TestSupport testSupport;

    private int createVehicle(String token, String vin) {
        return given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(Map.of("vin", vin, "licensePlate", vin + "-PLT", "make", "Ford", "model", "Transit",
                        "year", 2022, "vehicleType", "VAN"))
                .when().post("/api/v1/vehicles")
                .then().statusCode(201).extract().path("id");
    }

    private Map<String, Object> fuelPayload(int vehicleId, Instant purchasedAt, double liters, double cost, double odometer) {
        return Map.of("vehicleId", vehicleId, "purchasedAt", purchasedAt.toString(),
                "quantityLiters", liters, "cost", cost, "odometerKm", odometer);
    }

    @Test
    void firstFuelEntryIsNotFlaggedAsDuplicate() {
        String orgSlug = testSupport.createOrganization("Fuel Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@fuel.test");
        int vehicleId = createVehicle(token, "FUEL-VIN-1");

        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(fuelPayload(vehicleId, Instant.now(), 50.0, 90.0, 1000.0))
                .when().post("/api/v1/fuel/entries")
                .then().statusCode(201)
                .body("flaggedDuplicate", equalTo(false));
    }

    @Test
    void nearIdenticalEntryWithin30MinutesIsFlaggedAsDuplicate() {
        String orgSlug = testSupport.createOrganization("Fuel Dup Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@fueldup.test");
        int vehicleId = createVehicle(token, "FUEL-VIN-2");

        Instant t1 = Instant.now();
        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(fuelPayload(vehicleId, t1, 50.0, 90.0, 1000.0))
                .when().post("/api/v1/fuel/entries")
                .then().statusCode(201);

        // Same vehicle, 10 minutes later, essentially the same quantity/cost -> flagged.
        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(fuelPayload(vehicleId, t1.plus(10, ChronoUnit.MINUTES), 50.05, 90.10, 1000.0))
                .when().post("/api/v1/fuel/entries")
                .then().statusCode(201)
                .body("flaggedDuplicate", equalTo(true));
    }

    @Test
    void differentFuelEntriesAreNotFlagged() {
        String orgSlug = testSupport.createOrganization("Fuel NoDup Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@fuelnodup.test");
        int vehicleId = createVehicle(token, "FUEL-VIN-3");

        Instant t1 = Instant.now();
        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(fuelPayload(vehicleId, t1, 50.0, 90.0, 1000.0))
                .when().post("/api/v1/fuel/entries")
                .then().statusCode(201);

        // Same vehicle, soon after, but a materially different quantity/cost -> not flagged.
        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(fuelPayload(vehicleId, t1.plus(10, ChronoUnit.MINUTES), 30.0, 54.0, 1350.0))
                .when().post("/api/v1/fuel/entries")
                .then().statusCode(201)
                .body("flaggedDuplicate", equalTo(false));
    }

    @Test
    void fuelEfficiencyReportComputesKmPerLiterFillToFill() {
        String orgSlug = testSupport.createOrganization("Efficiency Org");
        String token = testSupport.registerAdmin(orgSlug, "admin@eff.test");
        int vehicleId = createVehicle(token, "EFF-VIN");

        Instant base = Instant.now().minus(10, ChronoUnit.DAYS);
        // Fill 1: odometer 1000, 40L. Fill 2: odometer 1400 (400km traveled), 40L -> 10 km/L.
        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(fuelPayload(vehicleId, base, 40.0, 70.0, 1000.0))
                .when().post("/api/v1/fuel/entries").then().statusCode(201);
        given().header("Authorization", "Bearer " + token).contentType(ContentType.JSON)
                .body(fuelPayload(vehicleId, base.plus(5, ChronoUnit.DAYS), 40.0, 72.0, 1400.0))
                .when().post("/api/v1/fuel/entries").then().statusCode(201);

        given().header("Authorization", "Bearer " + token)
                .when().get("/api/v1/fuel/vehicles/" + vehicleId + "/report")
                .then().statusCode(200)
                .body("averageFuelEfficiencyKmPerLiter", equalTo(10.0f))
                .body("totalFuelLiters", equalTo(80.0f));
    }
}
