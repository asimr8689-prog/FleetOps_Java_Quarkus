package com.fleetops.notification;

import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

/**
 * Notification dispatch. In this portfolio build, notifications are logged
 * (structured, so they're easy to pipe into an email/SMS/webhook sender
 * later) rather than actually emailed/texted - wiring a real provider is a
 * drop-in change to this one class.
 */
@ApplicationScoped
public class NotificationService {

    private static final Logger LOG = Logger.getLogger("com.fleetops.notifications");

    public void notifyUpcomingMaintenance(Long organizationId, Long vehicleId, Long maintenanceRecordId) {
        LOG.infof("[NOTIFY org=%d] Upcoming maintenance due soon for vehicle %d (record %d)",
                organizationId, vehicleId, maintenanceRecordId);
    }

    public void notifyDocumentExpiring(Long organizationId, Long vehicleId, String documentType, String expiresAt) {
        LOG.infof("[NOTIFY org=%d] Vehicle %d document '%s' expires on %s", organizationId, vehicleId, documentType, expiresAt);
    }

    public void notifyLicenseExpiring(Long organizationId, Long driverId, String expiresAt) {
        LOG.infof("[NOTIFY org=%d] Driver %d license expires on %s", organizationId, driverId, expiresAt);
    }

    public void notifyTripCompleted(Long organizationId, Long tripId) {
        LOG.infof("[NOTIFY org=%d] Trip %d completed", organizationId, tripId);
    }

    public void notifySuspiciousFuelEntry(Long organizationId, Long vehicleId, Long fuelEntryId, String reason) {
        LOG.warnf("[NOTIFY org=%d] Suspicious fuel entry %d for vehicle %d: %s", organizationId, fuelEntryId, vehicleId, reason);
    }
}
