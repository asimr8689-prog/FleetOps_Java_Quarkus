package com.fleetops.vehicle;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class VehicleDocumentRepository implements PanacheRepository<VehicleDocument> {
}
