package com.fleetops.maintenance;

import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Parameters;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class MaintenanceRepository implements PanacheRepository<MaintenanceRecord> {

    public Optional<MaintenanceRecord> findByIdForOrg(Long id, Long organizationId) {
        return find("id = ?1 and organizationId = ?2", id, organizationId).firstResultOptional();
    }

    public boolean vehicleUnderActiveMaintenance(Long vehicleId) {
        return count("vehicle.id = ?1 and status in ('SCHEDULED','IN_PROGRESS')", vehicleId) > 0;
    }

    public PanacheQuery<MaintenanceRecord> search(Long organizationId, Long vehicleId, String status) {
        StringBuilder jpql = new StringBuilder("organizationId = :orgId");
        Parameters params = Parameters.with("orgId", organizationId);
        if (vehicleId != null) {
            jpql.append(" and vehicle.id = :vehicleId");
            params = params.and("vehicleId", vehicleId);
        }
        if (status != null && !status.isBlank()) {
            jpql.append(" and status = :status");
            params = params.and("status", MaintenanceStatus.valueOf(status.toUpperCase()));
        }
        return find(jpql.toString(), Sort.by("scheduledDate").descending(), params);
    }

    public List<MaintenanceRecord> page(PanacheQuery<MaintenanceRecord> query, int page, int size) {
        return query.page(Page.of(page, size)).list();
    }

    public List<MaintenanceRecord> dueBefore(LocalDate date) {
        return list("nextDueDate is not null and nextDueDate <= ?1 and status != 'COMPLETED'", date);
    }
}
