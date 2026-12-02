package com.fleetops.fuel;

import com.fleetops.audit.AuditService;
import com.fleetops.common.ApiException;
import com.fleetops.common.PageRequest;
import com.fleetops.common.PageResponse;
import com.fleetops.driver.Driver;
import com.fleetops.driver.DriverRepository;
import com.fleetops.fuel.dto.ExpenseRequest;
import com.fleetops.fuel.dto.FuelEntryRequest;
import com.fleetops.fuel.dto.FuelEntryResponse;
import com.fleetops.fuel.dto.VehicleExpenseReport;
import com.fleetops.notification.NotificationService;
import com.fleetops.security.CurrentUser;
import com.fleetops.vehicle.Vehicle;
import com.fleetops.vehicle.VehicleRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

@ApplicationScoped
public class FuelService {

    @Inject
    FuelRepository fuelRepository;

    @Inject
    ExpenseRepository expenseRepository;

    @Inject
    VehicleRepository vehicleRepository;

    @Inject
    DriverRepository driverRepository;

    @Inject
    CurrentUser currentUser;

    @Inject
    AuditService auditService;

    @Inject
    NotificationService notificationService;

    @Transactional
    public FuelEntryResponse recordFuelEntry(FuelEntryRequest request) {
        Long orgId = currentUser.organizationId();
        Vehicle vehicle = vehicleRepository.findByIdForOrg(request.vehicleId(), orgId)
                .orElseThrow(() -> ApiException.notFound("Vehicle", request.vehicleId()));

        Driver driver = null;
        if (request.driverId() != null) {
            driver = driverRepository.findByIdForOrg(request.driverId(), orgId)
                    .orElseThrow(() -> ApiException.notFound("Driver", request.driverId()));
        }

        FuelEntry entry = new FuelEntry();
        entry.organizationId = orgId;
        entry.vehicle = vehicle;
        entry.driver = driver;
        entry.purchasedAt = request.purchasedAt();
        entry.quantityLiters = request.quantityLiters();
        entry.cost = request.cost();
        entry.odometerKm = request.odometerKm();
        entry.stationName = request.stationName();

        boolean duplicate = isSuspiciousDuplicate(entry);

        fuelRepository.persist(entry);

        auditService.record(orgId, currentUser.userId(), "FUEL_ENTRY_RECORDED", "FuelEntry", entry.id, null);
        if (duplicate) {
            notificationService.notifySuspiciousFuelEntry(orgId, vehicle.id, entry.id,
                    "Another entry for this vehicle exists within 30 minutes with a near-identical quantity/cost");
        }
        return FuelEntryResponse.from(entry, duplicate);
    }

    /**
     * Flags (does not block) a fuel entry as a likely duplicate when another
     * entry for the same vehicle, within a 30-minute window, has quantity and
     * cost both within 1% of this one - the classic "submitted the same
     * receipt twice" pattern.
     */
    private boolean isSuspiciousDuplicate(FuelEntry candidate) {
        List<FuelEntry> nearby = fuelRepository.potentialDuplicates(candidate.vehicle.id, candidate.purchasedAt);
        for (FuelEntry existing : nearby) {
            if (withinPercent(existing.quantityLiters, candidate.quantityLiters, 0.01) &&
                    withinPercent(existing.cost, candidate.cost, 0.01)) {
                return true;
            }
        }
        return false;
    }

    private boolean withinPercent(BigDecimal a, BigDecimal b, double tolerance) {
        if (a.signum() == 0 && b.signum() == 0) {
            return true;
        }
        BigDecimal diff = a.subtract(b).abs();
        BigDecimal base = a.abs().max(b.abs());
        if (base.signum() == 0) {
            return true;
        }
        return diff.divide(base, 6, RoundingMode.HALF_UP).doubleValue() <= tolerance;
    }

    public PageResponse<FuelEntryResponse> list(Long vehicleId, Integer page, Integer size) {
        Long orgId = currentUser.organizationId();
        PageRequest pr = PageRequest.of(page, size);
        var panacheQuery = fuelRepository.search(orgId, vehicleId);
        long total = panacheQuery.count();
        List<FuelEntryResponse> items = fuelRepository.page(panacheQuery, pr.page(), pr.size())
                .stream().map(e -> FuelEntryResponse.from(e, false)).toList();
        return PageResponse.of(items, pr.page(), pr.size(), total);
    }

    @Transactional
    public void recordExpense(ExpenseRequest request) {
        Long orgId = currentUser.organizationId();
        Vehicle vehicle = vehicleRepository.findByIdForOrg(request.vehicleId(), orgId)
                .orElseThrow(() -> ApiException.notFound("Vehicle", request.vehicleId()));

        ExpenseEntry expense = new ExpenseEntry();
        expense.organizationId = orgId;
        expense.vehicle = vehicle;
        expense.expenseType = request.expenseType();
        expense.amount = request.amount();
        expense.incurredAt = request.incurredAt();
        expense.note = request.note();
        expenseRepository.persist(expense);

        auditService.record(orgId, currentUser.userId(), "EXPENSE_RECORDED", "ExpenseEntry", expense.id,
                request.expenseType().name());
    }

    /**
     * Fuel efficiency (km/L) between consecutive fuel entries for a vehicle,
     * using the odometer delta over the fuel quantity of the later entry -
     * the standard "fill-to-fill" method.
     */
    public VehicleExpenseReport expenseReport(Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findByIdForOrg(vehicleId, currentUser.organizationId())
                .orElseThrow(() -> ApiException.notFound("Vehicle", vehicleId));

        List<FuelEntry> entries = fuelRepository.forVehicle(vehicle.id);
        entries.sort(Comparator.comparing(e -> e.purchasedAt));

        BigDecimal totalFuelCost = BigDecimal.ZERO;
        BigDecimal totalFuelLiters = BigDecimal.ZERO;
        BigDecimal totalDistance = BigDecimal.ZERO;
        // Fill-to-fill method: the liters put in at fill N are what was burned
        // getting from fill N-1 to fill N, so only entries from the 2nd fill
        // onward (paired with a positive distance) count toward efficiency.
        BigDecimal litersConsumedBetweenFills = BigDecimal.ZERO;

        for (int i = 0; i < entries.size(); i++) {
            FuelEntry entry = entries.get(i);
            totalFuelCost = totalFuelCost.add(entry.cost);
            totalFuelLiters = totalFuelLiters.add(entry.quantityLiters);
            if (i > 0) {
                BigDecimal distance = entry.odometerKm.subtract(entries.get(i - 1).odometerKm);
                if (distance.signum() > 0) {
                    totalDistance = totalDistance.add(distance);
                    litersConsumedBetweenFills = litersConsumedBetweenFills.add(entry.quantityLiters);
                }
            }
        }

        BigDecimal avgEfficiency = litersConsumedBetweenFills.signum() > 0
                ? totalDistance.divide(litersConsumedBetweenFills, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal totalOther = expenseRepository.forVehicle(vehicle.id).stream()
                .map(e -> e.amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new VehicleExpenseReport(vehicle.id, totalFuelCost, totalFuelLiters, totalOther,
                totalFuelCost.add(totalOther), avgEfficiency);
    }
}
