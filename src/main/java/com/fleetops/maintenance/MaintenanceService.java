package com.fleetops.maintenance;

import com.fleetops.audit.AuditService;
import com.fleetops.common.ApiException;
import com.fleetops.common.PageRequest;
import com.fleetops.common.PageResponse;
import com.fleetops.event.MaintenanceEventProducer;
import com.fleetops.maintenance.dto.MaintenanceCompletionRequest;
import com.fleetops.maintenance.dto.MaintenanceRequest;
import com.fleetops.maintenance.dto.MaintenanceResponse;
import com.fleetops.security.CurrentUser;
import com.fleetops.vehicle.Vehicle;
import com.fleetops.vehicle.VehicleRepository;
import com.fleetops.vehicle.VehicleStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Instant;
import java.util.List;

@ApplicationScoped
public class MaintenanceService {

    @Inject
    MaintenanceRepository maintenanceRepository;

    @Inject
    VehicleRepository vehicleRepository;

    @Inject
    CurrentUser currentUser;

    @Inject
    AuditService auditService;

    @Inject
    MaintenanceEventProducer maintenanceEventProducer;

    @Transactional
    public MaintenanceResponse schedule(MaintenanceRequest request) {
        Long orgId = currentUser.organizationId();
        Vehicle vehicle = vehicleRepository.findByIdForOrg(request.vehicleId(), orgId)
                .orElseThrow(() -> ApiException.notFound("Vehicle", request.vehicleId()));

        MaintenanceRecord record = new MaintenanceRecord();
        record.organizationId = orgId;
        record.vehicle = vehicle;
        record.maintenanceType = request.maintenanceType();
        record.description = request.description();
        record.scheduledDate = request.scheduledDate();
        record.nextDueOdometer = request.nextDueOdometer();
        record.nextDueDate = request.nextDueDate();
        maintenanceRepository.persist(record);

        // A vehicle scheduled for maintenance starting today or earlier is taken out of service immediately.
        if (!record.scheduledDate.isAfter(java.time.LocalDate.now()) && vehicle.status != VehicleStatus.IN_MAINTENANCE) {
            vehicle.status = VehicleStatus.IN_MAINTENANCE;
        }

        auditService.record(orgId, currentUser.userId(), "MAINTENANCE_SCHEDULED", "MaintenanceRecord", record.id, null);
        maintenanceEventProducer.publish(orgId, vehicle.id, record.id, "SCHEDULED");
        return MaintenanceResponse.from(record);
    }

    public MaintenanceResponse get(Long id) {
        return MaintenanceResponse.from(requireOwned(id));
    }

    public PageResponse<MaintenanceResponse> list(Long vehicleId, String status, Integer page, Integer size) {
        Long orgId = currentUser.organizationId();
        PageRequest pr = PageRequest.of(page, size);
        var panacheQuery = maintenanceRepository.search(orgId, vehicleId, status);
        long total = panacheQuery.count();
        List<MaintenanceResponse> items = maintenanceRepository.page(panacheQuery, pr.page(), pr.size())
                .stream().map(MaintenanceResponse::from).toList();
        return PageResponse.of(items, pr.page(), pr.size(), total);
    }

    @Transactional
    public MaintenanceResponse complete(Long id, MaintenanceCompletionRequest request) {
        MaintenanceRecord record = requireOwned(id);
        if (record.status == MaintenanceStatus.COMPLETED || record.status == MaintenanceStatus.CANCELLED) {
            throw ApiException.conflict("INVALID_TRANSITION", "Maintenance record is already " + record.status);
        }
        record.status = MaintenanceStatus.COMPLETED;
        record.completedDate = java.time.LocalDate.now();
        record.odometerAtService = request.odometerAtService();
        record.cost = request.cost();
        record.nextDueOdometer = request.nextDueOdometer();
        record.nextDueDate = request.nextDueDate();
        record.updatedAt = Instant.now();

        if (request.odometerAtService() != null &&
                request.odometerAtService().compareTo(record.vehicle.odometerKm) > 0) {
            record.vehicle.odometerKm = request.odometerAtService();
        }

        // Release the vehicle back to service only if no other maintenance is still open.
        if (!maintenanceRepository.vehicleUnderActiveMaintenance(record.vehicle.id)) {
            record.vehicle.status = VehicleStatus.AVAILABLE;
        }

        auditService.record(record.organizationId, currentUser.userId(), "MAINTENANCE_COMPLETED", "MaintenanceRecord", record.id,
                "cost=" + request.cost());
        maintenanceEventProducer.publish(record.organizationId, record.vehicle.id, record.id, "COMPLETED");
        return MaintenanceResponse.from(record);
    }

    /** Vehicles unavailable for a new trip because maintenance is scheduled/in progress right now. */
    public boolean isVehicleBlockedByMaintenance(Long vehicleId) {
        return maintenanceRepository.vehicleUnderActiveMaintenance(vehicleId);
    }

    MaintenanceRecord requireOwned(Long id) {
        return maintenanceRepository.findByIdForOrg(id, currentUser.organizationId())
                .orElseThrow(() -> ApiException.notFound("MaintenanceRecord", id));
    }
}
