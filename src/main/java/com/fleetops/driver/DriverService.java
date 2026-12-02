package com.fleetops.driver;

import com.fleetops.audit.AuditService;
import com.fleetops.common.ApiException;
import com.fleetops.common.PageRequest;
import com.fleetops.common.PageResponse;
import com.fleetops.driver.dto.DriverRequest;
import com.fleetops.driver.dto.DriverResponse;
import com.fleetops.security.CurrentUser;
import com.fleetops.trip.Trip;
import com.fleetops.trip.TripRepository;
import com.fleetops.trip.TripStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class DriverService {

    @Inject
    DriverRepository driverRepository;

    @Inject
    TripRepository tripRepository;

    @Inject
    CurrentUser currentUser;

    @Inject
    AuditService auditService;

    @Transactional
    public DriverResponse create(DriverRequest request) {
        Long orgId = currentUser.organizationId();
        if (driverRepository.licenseExists(orgId, request.licenseNumber())) {
            throw ApiException.conflict("DUPLICATE_LICENSE", "A driver with this license number already exists");
        }
        Driver driver = new Driver();
        driver.organizationId = orgId;
        driver.fullName = request.fullName();
        driver.phone = request.phone();
        driver.email = request.email();
        driver.licenseNumber = request.licenseNumber();
        driver.licenseExpiry = request.licenseExpiry();
        driverRepository.persist(driver);

        auditService.record(orgId, currentUser.userId(), "DRIVER_CREATED", "Driver", driver.id, null);
        return DriverResponse.from(driver);
    }

    public DriverResponse get(Long id) {
        return DriverResponse.from(requireOwned(id));
    }

    public PageResponse<DriverResponse> list(String availability, String query, Integer page, Integer size) {
        Long orgId = currentUser.organizationId();
        PageRequest pr = PageRequest.of(page, size);
        var panacheQuery = driverRepository.search(orgId, availability, query);
        long total = panacheQuery.count();
        List<DriverResponse> items = driverRepository.page(panacheQuery, pr.page(), pr.size())
                .stream().map(DriverResponse::from).toList();
        return PageResponse.of(items, pr.page(), pr.size(), total);
    }

    @Transactional
    public DriverResponse updateAvailability(Long id, DriverAvailability availability) {
        Driver driver = requireOwned(id);
        driver.availability = availability;
        auditService.record(driver.organizationId, currentUser.userId(), "DRIVER_AVAILABILITY_CHANGED", "Driver", driver.id,
                availability.name());
        return DriverResponse.from(driver);
    }

    public List<Trip> history(Long driverId) {
        requireOwned(driverId);
        return tripRepository.list("driver.id = ?1 order by scheduledStart desc", driverId);
    }

    /** Lightweight performance summary: completed trips, total distance, cancellation rate. */
    public Map<String, Object> performanceSummary(Long driverId) {
        requireOwned(driverId);
        List<Trip> trips = tripRepository.list("driver.id = ?1", driverId);
        long completed = trips.stream().filter(t -> t.status == TripStatus.COMPLETED).count();
        long cancelled = trips.stream().filter(t -> t.status == TripStatus.CANCELLED).count();
        BigDecimal totalDistance = trips.stream()
                .filter(t -> t.actualDistanceKm != null)
                .map(t -> t.actualDistanceKm)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return Map.of(
                "totalTrips", trips.size(),
                "completedTrips", completed,
                "cancelledTrips", cancelled,
                "cancellationRate", trips.isEmpty() ? 0.0 : (double) cancelled / trips.size(),
                "totalDistanceKm", totalDistance
        );
    }

    Driver requireOwned(Long id) {
        return driverRepository.findByIdForOrg(id, currentUser.organizationId())
                .orElseThrow(() -> ApiException.notFound("Driver", id));
    }
}
