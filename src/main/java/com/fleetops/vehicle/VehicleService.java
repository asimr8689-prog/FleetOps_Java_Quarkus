package com.fleetops.vehicle;

import com.fleetops.audit.AuditService;
import com.fleetops.cache.CacheService;
import com.fleetops.common.ApiException;
import com.fleetops.common.PageRequest;
import com.fleetops.common.PageResponse;
import com.fleetops.event.VehicleStatusEventProducer;
import com.fleetops.security.CurrentUser;
import com.fleetops.vehicle.dto.VehicleDocumentRequest;
import com.fleetops.vehicle.dto.VehicleRequest;
import com.fleetops.vehicle.dto.VehicleResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Instant;
import java.util.List;

@ApplicationScoped
public class VehicleService {

    @Inject
    VehicleRepository vehicleRepository;

    @Inject
    CurrentUser currentUser;

    @Inject
    AuditService auditService;

    @Inject
    CacheService cacheService;

    @Inject
    VehicleStatusEventProducer statusEventProducer;

    @Transactional
    public VehicleResponse create(VehicleRequest request) {
        Long orgId = currentUser.organizationId();
        if (vehicleRepository.vinExists(orgId, request.vin())) {
            throw ApiException.conflict("DUPLICATE_VIN", "A vehicle with this VIN already exists");
        }
        if (vehicleRepository.plateExists(orgId, request.licensePlate())) {
            throw ApiException.conflict("DUPLICATE_PLATE", "A vehicle with this license plate already exists");
        }

        Vehicle vehicle = new Vehicle();
        vehicle.organizationId = orgId;
        vehicle.vin = request.vin();
        vehicle.licensePlate = request.licensePlate();
        vehicle.make = request.make();
        vehicle.model = request.model();
        vehicle.year = request.year();
        vehicle.vehicleType = request.vehicleType();
        vehicle.insuranceExpiry = request.insuranceExpiry();
        vehicle.registrationExpiry = request.registrationExpiry();
        vehicleRepository.persist(vehicle);

        auditService.record(orgId, currentUser.userId(), "VEHICLE_CREATED", "Vehicle", vehicle.id, null);
        cacheService.invalidateFleetSummary(orgId);
        return VehicleResponse.from(vehicle);
    }

    public VehicleResponse get(Long id) {
        Vehicle vehicle = requireOwned(id);
        return VehicleResponse.from(vehicle);
    }

    public PageResponse<VehicleResponse> list(String status, String query, Integer page, Integer size) {
        Long orgId = currentUser.organizationId();
        PageRequest pr = PageRequest.of(page, size);
        var panacheQuery = vehicleRepository.search(orgId, status, query);
        long total = panacheQuery.count();
        List<VehicleResponse> items = vehicleRepository.page(panacheQuery, pr.page(), pr.size())
                .stream().map(VehicleResponse::from).toList();
        return PageResponse.of(items, pr.page(), pr.size(), total);
    }

    @Transactional
    public VehicleResponse updateStatus(Long id, VehicleStatus newStatus) {
        Vehicle vehicle = requireOwned(id);
        if (vehicle.status == VehicleStatus.IN_MAINTENANCE && newStatus == VehicleStatus.ASSIGNED) {
            throw ApiException.conflict("VEHICLE_UNAVAILABLE", "Vehicle is under maintenance and cannot be assigned");
        }
        VehicleStatus previous = vehicle.status;
        vehicle.status = newStatus;
        vehicle.updatedAt = Instant.now();

        auditService.record(vehicle.organizationId, currentUser.userId(), "VEHICLE_STATUS_CHANGED", "Vehicle", vehicle.id,
                previous + " -> " + newStatus);
        statusEventProducer.publish(vehicle.organizationId, vehicle.id, previous, newStatus);
        cacheService.invalidateFleetSummary(vehicle.organizationId);
        return VehicleResponse.from(vehicle);
    }

    @Transactional
    public void addDocument(Long vehicleId, VehicleDocumentRequest request) {
        Vehicle vehicle = requireOwned(vehicleId);
        VehicleDocument document = new VehicleDocument();
        document.vehicle = vehicle;
        document.documentType = request.documentType();
        document.referenceNo = request.referenceNo();
        document.issuedAt = request.issuedAt();
        document.expiresAt = request.expiresAt();
        document.persist();

        auditService.record(vehicle.organizationId, currentUser.userId(), "VEHICLE_DOCUMENT_ADDED", "Vehicle", vehicle.id,
                request.documentType());
    }

    Vehicle requireOwned(Long id) {
        return vehicleRepository.findByIdForOrg(id, currentUser.organizationId())
                .orElseThrow(() -> ApiException.notFound("Vehicle", id));
    }
}
