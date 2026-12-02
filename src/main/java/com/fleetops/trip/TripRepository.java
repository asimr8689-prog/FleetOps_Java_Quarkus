package com.fleetops.trip;

import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Parameters;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class TripRepository implements PanacheRepository<Trip> {

    private static final List<TripStatus> ACTIVE_STATUSES = List.of(TripStatus.SCHEDULED, TripStatus.ACTIVE);

    public Optional<Trip> findByIdForOrg(Long id, Long organizationId) {
        return find("id = ?1 and organizationId = ?2", id, organizationId).firstResultOptional();
    }

    /**
     * True if the vehicle already has a non-cancelled/non-completed trip whose
     * scheduled window overlaps [start, end). Used to prevent double-booking a
     * vehicle across two trips.
     */
    public boolean vehicleHasOverlap(Long vehicleId, Instant start, Instant end, Long excludeTripId) {
        String jpql = "vehicle.id = :vehicleId and status in :activeStatuses" +
                " and scheduledStart < :end and scheduledEnd > :start" +
                (excludeTripId != null ? " and id != :excludeId" : "");
        Parameters params = Parameters.with("vehicleId", vehicleId)
                .and("activeStatuses", ACTIVE_STATUSES)
                .and("start", start)
                .and("end", end);
        if (excludeTripId != null) {
            params = params.and("excludeId", excludeTripId);
        }
        return count(jpql, params) > 0;
    }

    /** Same overlap check for a driver, so one driver cannot be double-booked either. */
    public boolean driverHasOverlap(Long driverId, Instant start, Instant end, Long excludeTripId) {
        String jpql = "driver.id = :driverId and status in :activeStatuses" +
                " and scheduledStart < :end and scheduledEnd > :start" +
                (excludeTripId != null ? " and id != :excludeId" : "");
        Parameters params = Parameters.with("driverId", driverId)
                .and("activeStatuses", ACTIVE_STATUSES)
                .and("start", start)
                .and("end", end);
        if (excludeTripId != null) {
            params = params.and("excludeId", excludeTripId);
        }
        return count(jpql, params) > 0;
    }

    public PanacheQuery<Trip> search(Long organizationId, String statusFilter, Long vehicleId, Long driverId) {
        StringBuilder jpql = new StringBuilder("organizationId = :orgId");
        Parameters params = Parameters.with("orgId", organizationId);

        if (statusFilter != null && !statusFilter.isBlank()) {
            jpql.append(" and status = :status");
            params = params.and("status", TripStatus.valueOf(statusFilter.toUpperCase()));
        }
        if (vehicleId != null) {
            jpql.append(" and vehicle.id = :vehicleId");
            params = params.and("vehicleId", vehicleId);
        }
        if (driverId != null) {
            jpql.append(" and driver.id = :driverId");
            params = params.and("driverId", driverId);
        }
        return find(jpql.toString(), Sort.by("scheduledStart").descending(), params);
    }

    public List<Trip> page(PanacheQuery<Trip> query, int page, int size) {
        return query.page(Page.of(page, size)).list();
    }
}
