package com.fleetops.vehicle;

import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Parameters;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class VehicleRepository implements PanacheRepository<Vehicle> {

    public Optional<Vehicle> findByIdForOrg(Long id, Long organizationId) {
        return find("id = ?1 and organizationId = ?2", id, organizationId).firstResultOptional();
    }

    public boolean vinExists(Long organizationId, String vin) {
        return count("organizationId = ?1 and vin = ?2", organizationId, vin) > 0;
    }

    public boolean plateExists(Long organizationId, String plate) {
        return count("organizationId = ?1 and licensePlate = ?2", organizationId, plate) > 0;
    }

    public PanacheQuery<Vehicle> search(Long organizationId, String statusFilter, String query) {
        StringBuilder jpql = new StringBuilder("organizationId = :orgId");
        Parameters params = Parameters.with("orgId", organizationId);

        if (statusFilter != null && !statusFilter.isBlank()) {
            jpql.append(" and status = :status");
            params = params.and("status", VehicleStatus.valueOf(statusFilter.toUpperCase()));
        }
        if (query != null && !query.isBlank()) {
            jpql.append(" and (lower(licensePlate) like :q or lower(vin) like :q or lower(make) like :q or lower(model) like :q)");
            params = params.and("q", "%" + query.toLowerCase() + "%");
        }
        return find(jpql.toString(), Sort.by("id"), params);
    }

    public List<Vehicle> page(PanacheQuery<Vehicle> query, int page, int size) {
        return query.page(Page.of(page, size)).list();
    }
}
