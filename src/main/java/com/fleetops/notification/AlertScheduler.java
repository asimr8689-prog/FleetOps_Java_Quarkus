package com.fleetops.notification;

import com.fleetops.driver.Driver;
import com.fleetops.driver.DriverRepository;
import com.fleetops.event.MaintenanceEventProducer;
import com.fleetops.maintenance.MaintenanceRecord;
import com.fleetops.maintenance.MaintenanceRepository;
import com.fleetops.vehicle.VehicleDocument;
import com.fleetops.vehicle.VehicleDocumentRepository;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Daily batch job raising three kinds of advance-warning alerts: maintenance
 * coming due, vehicle documents (insurance/registration) about to expire, and
 * driver licenses about to expire. Each alert is also published as a
 * {@code MaintenanceEvent}/log line so the notification pipeline (currently
 * structured logging - see {@link NotificationService}) can fan it out.
 */
@ApplicationScoped
public class AlertScheduler {

    private static final int LOOKAHEAD_DAYS = 14;

    @Inject
    MaintenanceRepository maintenanceRepository;

    @Inject
    DriverRepository driverRepository;

    @Inject
    VehicleDocumentRepository vehicleDocumentRepository;

    @Inject
    NotificationService notificationService;

    @Inject
    MaintenanceEventProducer maintenanceEventProducer;

    @Scheduled(cron = "{fleetops.alerts.cron:0 0 7 * * ?}")
    @Transactional
    public void runDailyAlerts() {
        raiseUpcomingMaintenanceAlerts();
        raiseDocumentExpiryAlerts();
        raiseLicenseExpiryAlerts();
    }

    void raiseUpcomingMaintenanceAlerts() {
        LocalDate horizon = LocalDate.now().plusDays(LOOKAHEAD_DAYS);
        List<MaintenanceRecord> due = maintenanceRepository.dueBefore(horizon);
        for (MaintenanceRecord record : due) {
            notificationService.notifyUpcomingMaintenance(record.organizationId, record.vehicle.id, record.id);
            maintenanceEventProducer.publish(record.organizationId, record.vehicle.id, record.id, "UPCOMING_ALERT");
        }
    }

    void raiseDocumentExpiryAlerts() {
        LocalDate horizon = LocalDate.now().plusDays(LOOKAHEAD_DAYS);
        List<VehicleDocument> expiring = vehicleDocumentRepository.list("expiresAt <= ?1", horizon);
        for (VehicleDocument doc : expiring) {
            notificationService.notifyDocumentExpiring(doc.vehicle.organizationId, doc.vehicle.id, doc.documentType,
                    doc.expiresAt.toString());
        }
    }

    void raiseLicenseExpiryAlerts() {
        LocalDate horizon = LocalDate.now().plusDays(LOOKAHEAD_DAYS);
        List<Driver> expiring = driverRepository.licensesExpiringBefore(horizon);
        for (Driver driver : expiring) {
            notificationService.notifyLicenseExpiring(driver.organizationId, driver.id, driver.licenseExpiry.toString());
        }
    }
}
