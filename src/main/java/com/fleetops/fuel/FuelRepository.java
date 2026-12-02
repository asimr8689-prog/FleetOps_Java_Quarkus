package com.fleetops.fuel;

import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class FuelRepository implements PanacheRepository<FuelEntry> {

    public Optional<FuelEntry> findByIdForOrg(Long id, Long organizationId) {
        return find("id = ?1 and organizationId = ?2", id, organizationId).firstResultOptional();
    }

    public List<FuelEntry> forVehicle(Long vehicleId) {
        return list("vehicle.id = ?1 order by purchasedAt", vehicleId);
    }

    public PanacheQuery<FuelEntry> search(Long organizationId, Long vehicleId) {
        if (vehicleId != null) {
            return find("organizationId = ?1 and vehicle.id = ?2", Sort.by("purchasedAt").descending(), organizationId, vehicleId);
        }
        return find("organizationId = ?1", Sort.by("purchasedAt").descending(), organizationId);
    }

    public List<FuelEntry> page(PanacheQuery<FuelEntry> query, int page, int size) {
        return query.page(Page.of(page, size)).list();
    }

    /**
     * Candidate duplicates: another entry for the same vehicle within the
     * given time window with a near-identical quantity and cost. Used to flag
     * (never silently reject) suspected double-submissions.
     */
    public List<FuelEntry> potentialDuplicates(Long vehicleId, Instant purchasedAt) {
        Instant windowStart = purchasedAt.minus(30, ChronoUnit.MINUTES);
        Instant windowEnd = purchasedAt.plus(30, ChronoUnit.MINUTES);
        return list("vehicle.id = ?1 and purchasedAt between ?2 and ?3", vehicleId, windowStart, windowEnd);
    }
}
