package com.fleetops.driver;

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
public class DriverRepository implements PanacheRepository<Driver> {

    public Optional<Driver> findByIdForOrg(Long id, Long organizationId) {
        return find("id = ?1 and organizationId = ?2", id, organizationId).firstResultOptional();
    }

    public boolean licenseExists(Long organizationId, String licenseNumber) {
        return count("organizationId = ?1 and licenseNumber = ?2", organizationId, licenseNumber) > 0;
    }

    public PanacheQuery<Driver> search(Long organizationId, String availabilityFilter, String query) {
        StringBuilder jpql = new StringBuilder("organizationId = :orgId");
        Parameters params = Parameters.with("orgId", organizationId);

        if (availabilityFilter != null && !availabilityFilter.isBlank()) {
            jpql.append(" and availability = :availability");
            params = params.and("availability", DriverAvailability.valueOf(availabilityFilter.toUpperCase()));
        }
        if (query != null && !query.isBlank()) {
            jpql.append(" and (lower(fullName) like :q or lower(licenseNumber) like :q or phone like :q)");
            params = params.and("q", "%" + query.toLowerCase() + "%");
        }
        return find(jpql.toString(), Sort.by("id"), params);
    }

    public List<Driver> page(PanacheQuery<Driver> query, int page, int size) {
        return query.page(Page.of(page, size)).list();
    }

    public List<Driver> licensesExpiringBefore(LocalDate date) {
        return list("licenseExpiry <= ?1", date);
    }
}
