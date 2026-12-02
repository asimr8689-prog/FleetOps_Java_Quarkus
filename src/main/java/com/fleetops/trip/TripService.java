package com.fleetops.trip;

import com.fleetops.audit.AuditService;
import com.fleetops.common.ApiException;
import com.fleetops.common.PageRequest;
import com.fleetops.common.PageResponse;
import com.fleetops.driver.Driver;
import com.fleetops.driver.DriverAvailability;
import com.fleetops.driver.DriverRepository;
import com.fleetops.event.TripEventProducer;
import com.fleetops.security.CurrentUser;
import com.fleetops.trip.dto.TripRequest;
import com.fleetops.trip.dto.TripResponse;
import com.fleetops.vehicle.Vehicle;
import com.fleetops.vehicle.VehicleRepository;
import com.fleetops.vehicle.VehicleStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@ApplicationScoped
public class TripService {

    @Inject
    TripRepository tripRepository;

    @Inject
    VehicleRepository vehicleRepository;

    @Inject
    DriverRepository driverRepository;

    @Inject
    CurrentUser currentUser;

    @Inject
    AuditService auditService;

    @Inject
    TripEventProducer tripEventProducer;

    /**
     * Creating a trip is the one place three kinds of conflicts must all be
     * ruled out inside a single transaction: the vehicle must not already be
     * under maintenance/inactive, and neither the vehicle nor the driver may
     * have another active trip whose scheduled window overlaps this one.
     */
    @Transactional
    public TripResponse create(TripRequest request) {
        Long orgId = currentUser.organizationId();

        if (!request.scheduledEnd().isAfter(request.scheduledStart())) {
            throw ApiException.badRequest("scheduledEnd must be after scheduledStart");
        }

        Vehicle vehicle = vehicleRepository.findByIdForOrg(request.vehicleId(), orgId)
                .orElseThrow(() -> ApiException.notFound("Vehicle", request.vehicleId()));
        Driver driver = driverRepository.findByIdForOrg(request.driverId(), orgId)
                .orElseThrow(() -> ApiException.notFound("Driver", request.driverId()));

        if (vehicle.status == VehicleStatus.IN_MAINTENANCE || vehicle.status == VehicleStatus.INACTIVE) {
            throw ApiException.conflict("VEHICLE_UNAVAILABLE", "Vehicle is " + vehicle.status + " and cannot be scheduled for a trip");
        }
        if (driver.availability == DriverAvailability.SUSPENDED || driver.availability == DriverAvailability.OFF_DUTY) {
            throw ApiException.conflict("DRIVER_UNAVAILABLE", "Driver is " + driver.availability + " and cannot be scheduled for a trip");
        }
        if (tripRepository.vehicleHasOverlap(vehicle.id, request.scheduledStart(), request.scheduledEnd(), null)) {
            throw ApiException.conflict("VEHICLE_SCHEDULE_CONFLICT", "Vehicle already has an overlapping trip in this window");
        }
        if (tripRepository.driverHasOverlap(driver.id, request.scheduledStart(), request.scheduledEnd(), null)) {
            throw ApiException.conflict("DRIVER_SCHEDULE_CONFLICT", "Driver already has an overlapping trip in this window");
        }

        Trip trip = new Trip();
        trip.organizationId = orgId;
        trip.vehicle = vehicle;
        trip.driver = driver;
        trip.origin = request.origin();
        trip.destination = request.destination();
        trip.plannedDistanceKm = request.plannedDistanceKm();
        trip.scheduledStart = request.scheduledStart();
        trip.scheduledEnd = request.scheduledEnd();
        tripRepository.persist(trip);

        auditService.record(orgId, currentUser.userId(), "TRIP_SCHEDULED", "Trip", trip.id, null);
        tripEventProducer.publish(orgId, trip.id, vehicle.id, driver.id, "SCHEDULED");
        return TripResponse.from(trip);
    }

    public TripResponse get(Long id) {
        return TripResponse.from(requireOwned(id));
    }

    public PageResponse<TripResponse> list(String status, Long vehicleId, Long driverId, Integer page, Integer size) {
        Long orgId = currentUser.organizationId();
        PageRequest pr = PageRequest.of(page, size);
        var panacheQuery = tripRepository.search(orgId, status, vehicleId, driverId);
        long total = panacheQuery.count();
        List<TripResponse> items = tripRepository.page(panacheQuery, pr.page(), pr.size())
                .stream().map(TripResponse::from).toList();
        return PageResponse.of(items, pr.page(), pr.size(), total);
    }

    @Transactional
    public TripResponse start(Long id) {
        Trip trip = requireOwned(id);
        if (trip.status != TripStatus.SCHEDULED) {
            throw ApiException.conflict("INVALID_TRANSITION", "Only a SCHEDULED trip can be started");
        }
        trip.status = TripStatus.ACTIVE;
        trip.actualStart = Instant.now();
        trip.vehicle.status = VehicleStatus.ASSIGNED;
        trip.driver.availability = DriverAvailability.ON_TRIP;

        auditService.record(trip.organizationId, currentUser.userId(), "TRIP_STARTED", "Trip", trip.id, null);
        tripEventProducer.publish(trip.organizationId, trip.id, trip.vehicle.id, trip.driver.id, "STARTED");
        return TripResponse.from(trip);
    }

    @Transactional
    public TripResponse complete(Long id, BigDecimal actualDistanceKm) {
        Trip trip = requireOwned(id);
        if (trip.status != TripStatus.ACTIVE) {
            throw ApiException.conflict("INVALID_TRANSITION", "Only an ACTIVE trip can be completed");
        }
        trip.status = TripStatus.COMPLETED;
        trip.actualEnd = Instant.now();
        trip.actualDistanceKm = actualDistanceKm;
        trip.vehicle.status = VehicleStatus.AVAILABLE;
        trip.vehicle.odometerKm = trip.vehicle.odometerKm.add(actualDistanceKm);
        trip.driver.availability = DriverAvailability.AVAILABLE;

        auditService.record(trip.organizationId, currentUser.userId(), "TRIP_COMPLETED", "Trip", trip.id,
                "actualDistanceKm=" + actualDistanceKm);
        tripEventProducer.publish(trip.organizationId, trip.id, trip.vehicle.id, trip.driver.id, "COMPLETED");
        return TripResponse.from(trip);
    }

    @Transactional
    public TripResponse cancel(Long id, String reason) {
        Trip trip = requireOwned(id);
        if (trip.status == TripStatus.COMPLETED || trip.status == TripStatus.CANCELLED) {
            throw ApiException.conflict("INVALID_TRANSITION", "Trip is already " + trip.status);
        }
        boolean wasActive = trip.status == TripStatus.ACTIVE;
        trip.status = TripStatus.CANCELLED;
        if (wasActive) {
            trip.vehicle.status = VehicleStatus.AVAILABLE;
            trip.driver.availability = DriverAvailability.AVAILABLE;
        }

        auditService.record(trip.organizationId, currentUser.userId(), "TRIP_CANCELLED", "Trip", trip.id, reason);
        tripEventProducer.publish(trip.organizationId, trip.id, trip.vehicle.id, trip.driver.id, "CANCELLED");
        return TripResponse.from(trip);
    }

    Trip requireOwned(Long id) {
        return tripRepository.findByIdForOrg(id, currentUser.organizationId())
                .orElseThrow(() -> ApiException.notFound("Trip", id));
    }
}
