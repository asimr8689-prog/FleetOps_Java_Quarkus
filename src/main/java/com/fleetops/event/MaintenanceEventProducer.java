package com.fleetops.event;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.jboss.logging.Logger;

@ApplicationScoped
public class MaintenanceEventProducer {

    private static final Logger LOG = Logger.getLogger(MaintenanceEventProducer.class);

    @Channel("maintenance-events")
    Emitter<MaintenanceEvent> emitter;

    @Retry(maxRetries = 3, delay = 200)
    public void publish(Long organizationId, Long vehicleId, Long maintenanceRecordId, String type) {
        MaintenanceEvent event = MaintenanceEvent.of(organizationId, vehicleId, maintenanceRecordId, type);
        try {
            emitter.send(event);
        } catch (Exception e) {
            LOG.errorf(e, "Failed to publish maintenance event %s; will retry", event.eventId());
            throw e;
        }
    }
}
