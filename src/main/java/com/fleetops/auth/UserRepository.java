package com.fleetops.auth;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.Optional;

@ApplicationScoped
public class UserRepository implements PanacheRepository<User> {

    public Optional<User> findByOrgAndEmail(Long organizationId, String email) {
        return find("organizationId = ?1 and email = ?2", organizationId, email).firstResultOptional();
    }

    public Optional<User> findByEmailAnyOrg(String email) {
        return find("email", email).firstResultOptional();
    }
}
