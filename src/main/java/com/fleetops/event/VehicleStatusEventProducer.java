package com.fleetops.event;

import com.fleetops.vehicle.VehicleStatus;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.jboss.logging.Logger;

@ApplicationScoped
public class VehicleStatusEventProducer {

    private static final Logger LOG = Logger.getLogger(VehicleStatusEventProducer.class);

    @Channel("vehicle-status-events")
    Emitter<VehicleStatusEvent> emitter;

    @Retry(maxRetries = 3, delay = 200)
    public void publish(Long organizationId, Long vehicleId, VehicleStatus previous, VehicleStatus next) {
        VehicleStatusEvent event = VehicleStatusEvent.of(organizationId, vehicleId, previous, next);
        try {
            emitter.send(event);
        } catch (Exception e) {
            LOG.errorf(e, "Failed to publish vehicle status event %s for vehicle %d; will retry", event.eventId(), vehicleId);
            throw e;
        }
    }
}
