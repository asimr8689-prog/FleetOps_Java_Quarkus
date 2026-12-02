package com.fleetops.reporting;

import com.fleetops.driver.Driver;
import com.fleetops.driver.DriverRepository;
import com.fleetops.fuel.FuelEntry;
import com.fleetops.fuel.FuelRepository;
import com.fleetops.maintenance.MaintenanceRepository;
import com.fleetops.security.CurrentUser;
import com.fleetops.trip.Trip;
import com.fleetops.trip.TripRepository;
import com.fleetops.trip.TripStatus;
import com.fleetops.vehicle.Vehicle;
import com.fleetops.vehicle.VehicleRepository;
import com.fleetops.vehicle.VehicleStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@ApplicationScoped
public class ReportService {

    @Inject
    VehicleRepository vehicleRepository;

    @Inject
    TripRepository tripRepository;

    @Inject
    MaintenanceRepository maintenanceRepository;

    @Inject
    FuelRepository fuelRepository;

    @Inject
    DriverRepository driverRepository;

    @Inject
    CurrentUser currentUser;

    /** Fraction of the fleet currently assigned/on a trip vs. available/down. */
    public Map<String, Object> fleetUtilization() {
        Long orgId = currentUser.organizationId();
        List<Vehicle> vehicles = vehicleRepository.list("organizationId", orgId);
        Map<VehicleStatus, Long> byStatus = vehicles.stream()
                .collect(Collectors.groupingBy(v -> v.status, Collectors.counting()));

        long total = vehicles.size();
        long assigned = byStatus.getOrDefault(VehicleStatus.ASSIGNED, 0L);
        double utilization = total == 0 ? 0.0 : (double) assigned / total;

        return Map.of(
                "totalVehicles", total,
                "byStatus", byStatus,
                "utilizationRate", utilization
        );
    }

    /** Total maintenance + fuel + misc expense cost per vehicle. */
    public List<Map<String, Object>> vehicleOperatingCosts() {
        Long orgId = currentUser.organizationId();
        List<Vehicle> vehicles = vehicleRepository.list("organizationId", orgId);

        return vehicles.stream().map(v -> {
            BigDecimal maintenanceCost = maintenanceRepository.list("vehicle.id", v.id).stream()
                    .map(m -> m.cost == null ? BigDecimal.ZERO : m.cost)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal fuelCost = fuelRepository.forVehicle(v.id).stream()
                    .map(f -> f.cost)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return Map.<String, Object>of(
                    "vehicleId", v.id,
                    "licensePlate", v.licensePlate,
                    "maintenanceCost", maintenanceCost,
                    "fuelCost", fuelCost,
                    "totalCost", maintenanceCost.add(fuelCost)
            );
        }).toList();
    }

    /** Fuel efficiency (km/L, fill-to-fill) per vehicle, fleet-wide. */
    public List<Map<String, Object>> fuelEfficiencyReport() {
        Long orgId = currentUser.organizationId();
        List<Vehicle> vehicles = vehicleRepository.list("organizationId", orgId);

        return vehicles.stream().map(v -> {
            List<FuelEntry> entries = fuelRepository.forVehicle(v.id);
            entries.sort((a, b) -> a.purchasedAt.compareTo(b.purchasedAt));
            BigDecimal totalLiters = BigDecimal.ZERO;
            BigDecimal totalDistance = BigDecimal.ZERO;
            for (int i = 1; i < entries.size(); i++) {
                BigDecimal distance = entries.get(i).odometerKm.subtract(entries.get(i - 1).odometerKm);
                if (distance.signum() > 0) {
                    totalDistance = totalDistance.add(distance);
                    totalLiters = totalLiters.add(entries.get(i).quantityLiters);
                }
            }
            BigDecimal efficiency = totalLiters.signum() > 0
                    ? totalDistance.divide(totalLiters, 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            return Map.<String, Object>of("vehicleId", v.id, "licensePlate", v.licensePlate, "kmPerLiter", efficiency);
        }).toList();
    }

    /** Trip counts/distance per driver. */
    public List<Map<String, Object>> driverActivitySummary() {
        Long orgId = currentUser.organizationId();
        List<Driver> drivers = driverRepository.list("organizationId", orgId);

        return drivers.stream().map(d -> {
            List<Trip> trips = tripRepository.list("driver.id", d.id);
            long completed = trips.stream().filter(t -> t.status == TripStatus.COMPLETED).count();
            BigDecimal distance = trips.stream()
                    .filter(t -> t.actualDistanceKm != null)
                    .map(t -> t.actualDistanceKm)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return Map.<String, Object>of(
                    "driverId", d.id,
                    "fullName", d.fullName,
                    "totalTrips", trips.size(),
                    "completedTrips", completed,
                    "totalDistanceKm", distance
            );
        }).toList();
    }

    public String vehiclesToCsv() {
        Long orgId = currentUser.organizationId();
        StringBuilder csv = new StringBuilder("id,vin,licensePlate,make,model,year,status,odometerKm\n");
        for (Vehicle v : vehicleRepository.<Vehicle>list("organizationId", orgId)) {
            csv.append(v.id).append(',')
                    .append(v.vin).append(',')
                    .append(v.licensePlate).append(',')
                    .append(v.make).append(',')
                    .append(v.model).append(',')
                    .append(v.year).append(',')
                    .append(v.status).append(',')
                    .append(v.odometerKm).append('\n');
        }
        return csv.toString();
    }

    public String vehicleOperatingCostsToCsv() {
        StringBuilder csv = new StringBuilder("vehicleId,licensePlate,maintenanceCost,fuelCost,totalCost\n");
        for (Map<String, Object> row : vehicleOperatingCosts()) {
            csv.append(row.get("vehicleId")).append(',')
                    .append(row.get("licensePlate")).append(',')
                    .append(row.get("maintenanceCost")).append(',')
                    .append(row.get("fuelCost")).append(',')
                    .append(row.get("totalCost")).append('\n');
        }
        return csv.toString();
    }
}
