package com.fleetops.fuel;

import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@ApplicationScoped
public class ExpenseRepository implements PanacheRepository<ExpenseEntry> {

    public PanacheQuery<ExpenseEntry> search(Long organizationId, Long vehicleId) {
        if (vehicleId != null) {
            return find("organizationId = ?1 and vehicle.id = ?2", Sort.by("incurredAt").descending(), organizationId, vehicleId);
        }
        return find("organizationId = ?1", Sort.by("incurredAt").descending(), organizationId);
    }

    public List<ExpenseEntry> page(PanacheQuery<ExpenseEntry> query, int page, int size) {
        return query.page(Page.of(page, size)).list();
    }

    public List<ExpenseEntry> forVehicle(Long vehicleId) {
        return list("vehicle.id = ?1", vehicleId);
    }
}
