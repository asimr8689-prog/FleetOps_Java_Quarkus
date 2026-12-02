package com.fleetops.event;

import com.fleetops.cache.CacheService;
import com.fleetops.notification.NotificationService;
import io.smallrye.reactive.messaging.annotations.Blocking;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.jboss.logging.Logger;

/**
 * Asynchronous event processing for all three FleetOps topics. Each handler:
 *  1. Claims the event id via {@link ProcessedEventGuard} (idempotent - duplicate
 *     redeliveries are safely skipped).
 *  2. Applies the side effect (cache invalidation / notification dispatch).
 *  3. Lets an exception propagate so the reactive-messaging/Kafka client's
 *     retry and dead-letter handling (configured in application.properties for
 *     production deployments) takes over on genuine failures.
 */
@ApplicationScoped
public class EventConsumers {

    private static final Logger LOG = Logger.getLogger(EventConsumers.class);

    @Inject
    ProcessedEventGuard processedEventGuard;

    @Inject
    CacheService cacheService;

    @Inject
    NotificationService notificationService;

    @Incoming("vehicle-status-events-in")
    @Blocking
    public void onVehicleStatusEvent(VehicleStatusEvent event) {
        if (!processedEventGuard.claim(event.eventId(), "VEHICLE_STATUS")) {
            LOG.debugf("Skipping already-processed vehicle status event %s", event.eventId());
            return;
        }
        cacheService.invalidateFleetSummary(event.organizationId());
        LOG.infof("Vehicle %d status: %s -> %s", event.vehicleId(), event.previousStatus(), event.newStatus());
    }

    @Incoming("trip-events-in")
    @Blocking
    public void onTripEvent(TripEvent event) {
        if (!processedEventGuard.claim(event.eventId(), "TRIP")) {
            LOG.debugf("Skipping already-processed trip event %s", event.eventId());
            return;
        }
        if ("COMPLETED".equals(event.type())) {
            notificationService.notifyTripCompleted(event.organizationId(), event.tripId());
        }
        cacheService.invalidateFleetSummary(event.organizationId());
    }

    @Incoming("maintenance-events-in")
    @Blocking
    public void onMaintenanceEvent(MaintenanceEvent event) {
        if (!processedEventGuard.claim(event.eventId(), "MAINTENANCE")) {
            LOG.debugf("Skipping already-processed maintenance event %s", event.eventId());
            return;
        }
        if ("UPCOMING_ALERT".equals(event.type())) {
            notificationService.notifyUpcomingMaintenance(event.organizationId(), event.vehicleId(), event.maintenanceRecordId());
        }
        cacheService.invalidateFleetSummary(event.organizationId());
    }
}
